package repository.file;

import exception.BusinessException;
import exception.InsufficientStockException;
import model.Criteria.*;
import model.*;
import repository.Repositories.*;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public final class FileRepositories {
    private FileRepositories() {}

    public static class FileProductRepository extends FileRepository<Product, String> implements ProductRepository {
        public FileProductRepository(Path file) { super(file); }

        @Override
        public Page<Product> search(ProductCriteria c, int page, int size) {
            ProductSort sort = (c != null && c.sort() != null) ? c.sort() : ProductSort.NAME;
            List<Product> filtered = data.values().stream()
                    .filter(p -> c == null || c.keyword() == null || c.keyword().isBlank()
                            || p.getId().toLowerCase().contains(c.keyword().toLowerCase())
                            || p.getName().toLowerCase().contains(c.keyword().toLowerCase()))
                    .filter(p -> c == null || c.group() == null || c.group().isBlank()
                            || p.getGroup().equalsIgnoreCase(c.group()))
                    .filter(p -> c == null || c.unit() == null || p.getUnit() == c.unit())
                    .filter(p -> c == null || !c.belowMinOnly() || p.getStock() < p.getMinStock())
                    .sorted(sort.getComparator())
                    .collect(Collectors.toList());
            return Page.of(filtered, page, size);
        }
    }

    public static class FileSupplierRepository extends FileRepository<Supplier, String> implements SupplierRepository {
        public FileSupplierRepository(Path file) { super(file); }
    }

    public static class FileVoucherRepository extends FileRepository<Voucher, String> implements VoucherRepository {
        private final FileProductRepository productRepo;
        private final FileSupplierRepository supplierRepo;

        public FileVoucherRepository(Path file, FileProductRepository productRepo, FileSupplierRepository supplierRepo) {
            super(file);
            this.productRepo = productRepo;
            this.supplierRepo = supplierRepo;
        }

        @Override
        public void complete(String voucherId) throws BusinessException {
            Voucher v = data.get(voucherId);
            if (v == null) throw new BusinessException("Không tìm thấy phiếu: " + voucherId);
            if (v.getStatus() != VoucherStatus.DRAFT) {
                throw new BusinessException("Chỉ được hoàn tất phiếu ở trạng thái Nháp.");
            }
            if (v.getLines().isEmpty()) {
                throw new BusinessException("Phiếu phải có ít nhất 1 dòng hàng hóa.");
            }
            if (v.getType() == VoucherType.IMPORT && (v.getSupplierId() == null || v.getSupplierId().isBlank())) {
                throw new BusinessException("Phiếu nhập bắt buộc phải có nhà cung cấp.");
            }

            // Kiểm tra toàn bộ dòng trước khi cập nhật (TC-02: báo mọi mặt hàng thiếu)
            List<String> errors = new ArrayList<>();
            InsufficientStockException firstEx = null;
            for (VoucherLine line : v.getLines()) {
                Product p = productRepo.findById(line.getProductId())
                        .orElseThrow(() -> new BusinessException("Không tồn tại mã hàng: " + line.getProductId()));
                int delta = v.getType().sign() * line.getQuantity();
                if (p.getStock() + delta < 0) {
                    int needed = Math.abs(delta);
                    if (firstEx == null) firstEx = new InsufficientStockException(p.getId(), p.getStock(), needed);
                    errors.add(String.format("%s (tồn %d, cần %d)", p.getId(), p.getStock(), needed));
                }
            }
            if (!errors.isEmpty()) {
                if (errors.size() == 1) throw firstEx;
                throw new BusinessException("Không đủ tồn kho cho các mặt hàng: " + String.join("; ", errors));
            }

            // Cập nhật tồn kho
            for (VoucherLine line : v.getLines()) {
                Product p = productRepo.findById(line.getProductId()).get();
                int delta = v.getType().sign() * line.getQuantity();
                p.setStock(p.getStock() + delta);
                if (v.getType() == VoucherType.IMPORT) {
                    p.setLastImportPrice(line.getUnitPrice());
                }
            }
            v.setStatus(VoucherStatus.COMPLETED);
            v.setCompletedAt(LocalDateTime.now());
            productRepo.save();
            save();
        }

        @Override
        public void cancel(String voucherId) throws BusinessException {
            Voucher v = data.get(voucherId);
            if (v == null) throw new BusinessException("Không tìm thấy phiếu: " + voucherId);
            if (v.getStatus() != VoucherStatus.COMPLETED) {
                throw new BusinessException("Chỉ được hủy phiếu đã hoàn tất.");
            }

            // Đảo ngược dấu: -sign() * quantity
            for (VoucherLine line : v.getLines()) {
                Product p = productRepo.findById(line.getProductId())
                        .orElseThrow(() -> new BusinessException("Không tồn tại mã hàng: " + line.getProductId()));
                int reverseDelta = -v.getType().sign() * line.getQuantity();
                if (p.getStock() + reverseDelta < 0) {
                    throw new InsufficientStockException(p.getId(), p.getStock(), Math.abs(reverseDelta));
                }
            }

            for (VoucherLine line : v.getLines()) {
                Product p = productRepo.findById(line.getProductId()).get();
                p.setStock(p.getStock() + (-v.getType().sign() * line.getQuantity()));
            }
            v.setStatus(VoucherStatus.CANCELLED);
            productRepo.save();
            save();
        }

        @Override
        public void saveLines(Voucher voucher) {
            update(voucher);
        }

        @Override
        public Page<VoucherView> search(VoucherCriteria c, int page, int size) {
            VoucherSort sort = (c != null && c.sort() != null) ? c.sort() : VoucherSort.NEWEST;
            List<VoucherView> list = data.values().stream()
                    .filter(v -> c == null || c.type() == null || v.getType() == c.type())
                    .filter(v -> c == null || c.supplierId() == null || c.supplierId().isBlank()
                            || c.supplierId().equalsIgnoreCase(v.getSupplierId()))
                    .filter(v -> c == null || c.from() == null || !v.getCreatedAt().toLocalDate().isBefore(c.from()))
                    .filter(v -> c == null || c.to() == null || !v.getCreatedAt().toLocalDate().isAfter(c.to()))
                    .filter(v -> c == null || c.status() == null || v.getStatus() == c.status())
                    .filter(v -> c == null || c.createdBy() == null || c.createdBy().isBlank()
                            || v.getCreatedBy().toLowerCase().contains(c.createdBy().toLowerCase()))
                    .map(v -> new VoucherView(
                            v.getId(), v.getType(), v.getCreatedAt(), resolvePartner(v),
                            v.getCreatedBy(), v.getLines().size(), v.total(), v.getStatus()))
                    .sorted(sort.getComparator())
                    .collect(Collectors.toList());
            return Page.of(list, page, size);
        }

        @Override
        public List<StockCardRow> stockCard(String productId) {
            return data.values().stream()
                    .filter(v -> v.getStatus() == VoucherStatus.COMPLETED)
                    .filter(v -> v.line(productId).isPresent())
                    .sorted(Comparator.comparing(Voucher::getCompletedAt))
                    .map(v -> {
                        VoucherLine l = v.line(productId).get();
                        int change = v.getType().sign() * l.getQuantity();
                        LocalDateTime time = (v.getCompletedAt() != null) ? v.getCompletedAt() : v.getCreatedAt();
                        return new StockCardRow(time, v.getId(), v.getType(), change, l.getUnitPrice(), resolvePartner(v), 0);
                    })
                    .collect(Collectors.toList());
        }

        private String resolvePartner(Voucher v) {
            if (v.getType() == VoucherType.IMPORT) {
                return supplierRepo.findById(v.getSupplierId()).map(Supplier::getName).orElse(v.getSupplierId());
            } else if (v.getType() == VoucherType.EXPORT) {
                return (v.getCustomerName() != null) ? v.getCustomerName() : "Khách lẻ";
            }
            return "Kiểm kê";
        }

        @Override
        public boolean existsByProduct(String productId) {
            return data.values().stream().anyMatch(v -> v.line(productId).isPresent());
        }

        @Override
        public boolean existsBySupplier(String supplierId) {
            return data.values().stream().anyMatch(v -> supplierId.equalsIgnoreCase(v.getSupplierId()));
        }

        @Override
        public String nextId(VoucherType type) {
            String prefix = type.getPrefix() + "-";
            int max = data.keySet().stream()
                    .filter(id -> id.startsWith(prefix))
                    .mapToInt(id -> {
                        try { return Integer.parseInt(id.substring(prefix.length())); }
                        catch (NumberFormatException e) { return 0; }
                    })
                    .max().orElse(0);
            return String.format("%s%04d", prefix, max + 1);
        }
    }
}
