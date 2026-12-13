package service;

import annotation.Author;
import model.Criteria.Reorder;
import model.*;
import repository.Repositories.*;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.Map.Entry;
import java.util.stream.Collectors;

@Author(name = "Thành viên 3", task = "Báo cáo & Thống kê bằng Stream API")
public class ReportService {
    private final VoucherRepository voucherRepo;
    private final ProductRepository productRepo;
    private final SupplierRepository supplierRepo;

    public ReportService(VoucherRepository voucherRepo, ProductRepository productRepo, SupplierRepository supplierRepo) {
        this.voucherRepo = voucherRepo;
        this.productRepo = productRepo;
        this.supplierRepo = supplierRepo;
    }

    // TK-01: Hàng dưới mức tồn tối thiểu và số lượng cần đặt thêm (để đạt 2 * minStock)
    public List<Reorder> belowMinimum() {
        return productRepo.findAll().stream()
                .filter(p -> p.getStock() < p.getMinStock())
                .map(p -> new Reorder(p, Math.max(1, p.getMinStock() * 2 - p.getStock())))
                .sorted(Comparator.comparingInt(r -> r.product().getStock()))
                .collect(Collectors.toList());
    }

    // TK-02: Tổng giá trị tồn kho theo nhóm hàng
    public Map<String, Double> stockValueByGroup() {
        return productRepo.findAll().stream()
                .collect(Collectors.groupingBy(
                        Product::getGroup,
                        Collectors.summingDouble(Product::stockValue)
                ));
    }

    // TK-03: Tổng giá trị nhập / xuất theo tháng (Map lồng)
    public Map<YearMonth, Map<VoucherType, Double>> flowByMonth() {
        return voucherRepo.findAll().stream()
                .filter(v -> v.getStatus() == VoucherStatus.COMPLETED)
                .filter(v -> v.getType() == VoucherType.IMPORT || v.getType() == VoucherType.EXPORT)
                .collect(Collectors.groupingBy(
                        v -> YearMonth.from(v.getCompletedAt() != null ? v.getCompletedAt() : v.getCreatedAt()),
                        TreeMap::new,
                        Collectors.groupingBy(
                                Voucher::getType,
                                Collectors.summingDouble(Voucher::total)
                        )
                ));
    }

    // TK-04: Top n hàng xuất nhiều nhất
    public List<Entry<String, Integer>> topExported(int n) {
        Map<String, Integer> totals = voucherRepo.findAll().stream()
                .filter(v -> v.getStatus() == VoucherStatus.COMPLETED && v.getType() == VoucherType.EXPORT)
                .flatMap(v -> v.getLines().stream())
                .collect(Collectors.groupingBy(
                        VoucherLine::getProductId,
                        Collectors.summingInt(VoucherLine::getQuantity)
                ));
        return totals.entrySet().stream()
                .sorted(Entry.<String, Integer>comparingByValue().reversed())
                .limit(n)
                .collect(Collectors.toList());
    }

    // TK-05: Nhà cung cấp có giá trị nhập lớn nhất
    public Optional<Entry<String, Double>> topSupplier() {
        Map<String, Double> bySupplier = voucherRepo.findAll().stream()
                .filter(v -> v.getStatus() == VoucherStatus.COMPLETED && v.getType() == VoucherType.IMPORT)
                .filter(v -> v.getSupplierId() != null)
                .collect(Collectors.groupingBy(
                        v -> supplierRepo.findById(v.getSupplierId()).map(Supplier::getName).orElse(v.getSupplierId()),
                        Collectors.summingDouble(Voucher::total)
                ));
        return bySupplier.entrySet().stream()
                .max(Entry.comparingByValue());
    }

    // TK-06: Hàng "chết": còn tồn nhưng không có phiếu xuất trong 30 ngày
    public List<Product> deadStock() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(30);
        Set<String> activeProducts = voucherRepo.findAll().stream()
                .filter(v -> v.getStatus() == VoucherStatus.COMPLETED && v.getType() == VoucherType.EXPORT)
                .filter(v -> (v.getCompletedAt() != null ? v.getCompletedAt() : v.getCreatedAt()).isAfter(cutoff))
                .flatMap(v -> v.getLines().stream())
                .map(VoucherLine::getProductId)
                .collect(Collectors.toSet());

        return productRepo.findAll().stream()
                .filter(p -> p.getStock() > 0 && !activeProducts.contains(p.getId()))
                .collect(Collectors.toList());
    }

    // TK-07: Chênh lệch kiểm kê (giá trị) theo nhóm hàng
    public Map<String, Double> stocktakeDiffByGroup() {
        Map<String, String> groupMap = productRepo.findAll().stream()
                .collect(Collectors.toMap(Product::getId, Product::getGroup));

        return voucherRepo.findAll().stream()
                .filter(v -> v.getStatus() == VoucherStatus.COMPLETED && v.getType() == VoucherType.ADJUST)
                .flatMap(v -> v.getLines().stream())
                .collect(Collectors.groupingBy(
                        l -> groupMap.getOrDefault(l.getProductId(), "Khác"),
                        Collectors.summingDouble(VoucherLine::amount)
                ));
    }
}