package model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;

public final class Criteria {
    private Criteria() {}

    public enum ProductSort {
        NAME("Tên", "p.name ASC", Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER)),
        STOCK_ASC("Tồn kho ít nhất", "p.stock ASC, p.id ASC", Comparator.comparingInt(Product::getStock).thenComparing(Product::getId)),
        VALUE_DESC("Giá trị tồn lớn nhất", "(p.stock * p.last_import_price) DESC", Comparator.comparingDouble(Product::stockValue).reversed());

        private final String label;
        private final String sql;
        private final Comparator<Product> comparator;

        ProductSort(String label, String sql, Comparator<Product> comparator) {
            this.label = label;
            this.sql = sql;
            this.comparator = comparator;
        }

        public String getSql() { return sql; }
        public Comparator<Product> getComparator() { return comparator; }
        @Override public String toString() { return label; }
    }

    public enum VoucherSort {
        NEWEST("Mới nhất", "v.created_at DESC", Comparator.comparing(VoucherView::createdAt).reversed()),
        TOTAL_DESC("Tổng tiền giảm dần", "total DESC", Comparator.comparingDouble(VoucherView::total).reversed());

        private final String label;
        private final String sql;
        private final Comparator<VoucherView> comparator;

        VoucherSort(String label, String sql, Comparator<VoucherView> comparator) {
            this.label = label;
            this.sql = sql;
            this.comparator = comparator;
        }

        public String getSql() { return sql; }
        public Comparator<VoucherView> getComparator() { return comparator; }
        @Override public String toString() { return label; }
    }

    public record ProductCriteria(String keyword, String group, Unit unit, boolean belowMinOnly, ProductSort sort) {}
    public record VoucherCriteria(VoucherType type, String supplierId, LocalDate from, LocalDate to,
                                  VoucherStatus status, String createdBy, VoucherSort sort) {}
    public record VoucherView(String id, VoucherType type, LocalDateTime createdAt, String partner,
                              String createdBy, int lines, double total, VoucherStatus status) {}
    public record StockCardRow(LocalDateTime time, String voucherId, VoucherType type, int change,
                               double unitPrice, String partner, int balance) {}
    public record Reorder(Product product, int need) {}
}