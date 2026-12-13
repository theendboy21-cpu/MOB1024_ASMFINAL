package service;

import annotation.Author;
import exception.BusinessException;
import exception.NotFoundException;
import model.Criteria.*;
import model.*;
import repository.Repositories.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Author(name = "Thành viên 2", task = "Nghiệp vụ Phiếu Nhập/Xuất/Kiểm kê & Thẻ kho")
public class VoucherService {
    private final VoucherRepository voucherRepo;
    private final ProductRepository productRepo;
    private final SupplierRepository supplierRepo;

    public VoucherService(VoucherRepository voucherRepo, ProductRepository productRepo, SupplierRepository supplierRepo) {
        this.voucherRepo = voucherRepo;
        this.productRepo = productRepo;
        this.supplierRepo = supplierRepo;
    }

    public Voucher get(String id) throws NotFoundException {
        return voucherRepo.findById(id.trim().toUpperCase())
                .orElseThrow(() -> new NotFoundException("Phiếu kho", id));
    }

    public Voucher createDraft(VoucherType type, String supplierId, String customerName, String createdBy, String note) throws NotFoundException {
        if (type == VoucherType.IMPORT) {
            if (supplierId == null || !supplierRepo.existsById(supplierId.trim().toUpperCase())) {
                throw new NotFoundException("Nhà cung cấp", supplierId);
            }
        }
        String id = voucherRepo.nextId(type);
        Voucher v = new Voucher(id, type, supplierId, customerName, createdBy, LocalDateTime.now(), null, VoucherStatus.DRAFT, note);
        voucherRepo.insert(v);
        return v;
    }

    public void setLine(String voucherId, String productId, int quantity, Double unitPrice) throws NotFoundException, BusinessException {
        Voucher v = get(voucherId);
        if (v.getStatus() != VoucherStatus.DRAFT) {
            throw new BusinessException("Chỉ được sửa phiếu ở trạng thái Nháp (BR-02).");
        }
        Product p = productRepo.findById(productId.trim().toUpperCase())
                .orElseThrow(() -> new NotFoundException("Hàng hóa", productId));

        double price = (unitPrice != null) ? unitPrice : p.getLastImportPrice();
        v.addLine(p.getId(), quantity, price);
        voucherRepo.saveLines(v);
    }

    public void removeLine(String voucherId, String productId) throws NotFoundException, BusinessException {
        Voucher v = get(voucherId);
        if (v.getStatus() != VoucherStatus.DRAFT) {
            throw new BusinessException("Chỉ được sửa phiếu ở trạng thái Nháp (BR-02).");
        }
        boolean removed = v.getLines().removeIf(l -> l.getProductId().equalsIgnoreCase(productId.trim()));
        if (!removed) {
            throw new NotFoundException("Dòng hàng trong phiếu", productId);
        }
        voucherRepo.saveLines(v);
    }

    public void complete(String id) throws NotFoundException, BusinessException {
        Voucher v = get(id);
        voucherRepo.complete(v.getId());
    }

    public void cancel(String id) throws NotFoundException, BusinessException {
        Voucher v = get(id);
        voucherRepo.cancel(v.getId());
    }

    public List<Product> productsOfGroup(String group) {
        return productRepo.findAll().stream()
                .filter(p -> p.getGroup().equalsIgnoreCase(group.trim()))
                .sorted(Comparator.comparing(Product::getId))
                .collect(Collectors.toList());
    }

    public Voucher stocktake(Map<String, Integer> counted, String createdBy) throws NotFoundException, BusinessException {
        List<VoucherLine> diffLines = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counted.entrySet()) {
            Product p = productRepo.findById(entry.getKey())
                    .orElseThrow(() -> new NotFoundException("Hàng hóa", entry.getKey()));
            int diff = entry.getValue() - p.getStock();
            if (diff != 0) {
                diffLines.add(new VoucherLine(p.getId(), diff, p.getLastImportPrice()));
            }
        }
        if (diffLines.isEmpty()) {
            return null;
        }
        Voucher v = createDraft(VoucherType.ADJUST, null, null, createdBy, "Kiểm kê điều chỉnh tồn kho");
        v.getLines().addAll(diffLines);
        voucherRepo.saveLines(v);
        voucherRepo.complete(v.getId());
        return get(v.getId());
    }

    public List<StockCardRow> stockCard(String productId) throws NotFoundException {
        Product p = productRepo.findById(productId.trim().toUpperCase())
                .orElseThrow(() -> new NotFoundException("Hàng hóa", productId));
        List<StockCardRow> raw = voucherRepo.stockCard(p.getId());
        List<StockCardRow> result = new ArrayList<>();
        int balance = 0;
        for (StockCardRow r : raw) {
            balance += r.change();
            result.add(new StockCardRow(r.time(), r.voucherId(), r.type(), r.change(), r.unitPrice(), r.partner(), balance));
        }
        return result;
    }

    public Page<VoucherView> search(VoucherCriteria c, int page, int size) {
        return voucherRepo.search(c, page, size);
    }

    public Path exportHtml(String id, String path) throws NotFoundException, IOException {
        Voucher v = get(id);
        String partner = switch (v.getType()) {
            case IMPORT -> supplierRepo.findById(v.getSupplierId()).map(Supplier::getName).orElse(v.getSupplierId());
            case EXPORT -> v.getCustomerName() != null ? v.getCustomerName() : "Khách lẻ";
            case ADJUST -> "Kiểm kê nội bộ";
        };

        StringBuilder rowsHtml = new StringBuilder();
        int stt = 1;
        for (VoucherLine l : v.getLines()) {
            Optional<Product> pOpt = productRepo.findById(l.getProductId());
            String pName = pOpt.map(Product::getName).orElse(l.getProductId());
            String unit = pOpt.map(p -> p.getUnit().getLabel()).orElse("");
            rowsHtml.append(String.format("""
                    <tr>
                        <td style="text-align:center">%d</td>
                        <td>%s (%s)</td>
                        <td style="text-align:center">%s</td>
                        <td style="text-align:right">%d</td>
                        <td style="text-align:right">%,.0f</td>
                        <td style="text-align:right">%,.0f</td>
                    </tr>
                    """, stt++, pName, l.getProductId(), unit, l.getQuantity(), l.getUnitPrice(), l.amount()));
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        String html = """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                    <meta charset="UTF-8">
                    <title>Phiếu %s</title>
                    <style>
                        body { font-family: Arial, sans-serif; margin: 40px; color: #222; }
                        h2 { text-align: center; text-transform: uppercase; margin-bottom: 5px; }
                        .meta { margin: 20px 0; line-height: 1.6; }
                        table { width: 100%%; border-collapse: collapse; margin-top: 15px; }
                        th, td { border: 1px solid #444; padding: 8px; }
                        th { background: #f2f2f2; }
                        .sign { display: flex; justify-content: space-between; margin-top: 50px; text-align: center; }
                    </style>
                </head>
                <body>
                    <h2>PHIẾU %s KHO (%s)</h2>
                    <div class="meta">
                        <strong>Mã phiếu:</strong> %s <br>
                        <strong>Ngày lập:</strong> %s <br>
                        <strong>Đối tác:</strong> %s <br>
                        <strong>Người lập:</strong> %s <br>
                        <strong>Ghi chú:</strong> %s
                    </div>
                    <table>
                        <thead>
                            <tr>
                                <th>STT</th>
                                <th>Tên hàng hóa</th>
                                <th>ĐVT</th>
                                <th>Số lượng</th>
                                <th>Đơn giá</th>
                                <th>Thành tiền</th>
                            </tr>
                        </thead>
                        <tbody>
                            %s
                        </tbody>
                        <tfoot>
                            <tr>
                                <th colspan="5" style="text-align:right">TỔNG CỘNG</th>
                                <th style="text-align:right">%,.0f VNĐ</th>
                            </tr>
                        </tfoot>
                    </table>
                    <div class="sign">
                        <div><strong>Người lập phiếu</strong><br><br><br>%s</div>
                        <div><strong>Đối tác / Người nhận</strong><br><br><br>(Ký, họ tên)</div>
                        <div><strong>Thủ kho</strong><br><br><br>(Ký, họ tên)</div>
                    </div>
                </body>
                </html>
                """.formatted(
                v.getId(), v.getType().getLabel(), v.getStatus().getLabel(),
                v.getId(), v.getCreatedAt().format(fmt), partner, v.getCreatedBy(), v.getNote(),
                rowsHtml.toString(), v.total(), v.getCreatedBy()
        );

        Path out = Path.of(path);
        if (out.getParent() != null) Files.createDirectories(out.getParent());
        Files.writeString(out, html, StandardCharsets.UTF_8);
        return out;
    }
}