package repository.jdbc;

import exception.BusinessException;
import exception.DataAccessException;
import exception.InsufficientStockException;
import model.Criteria.*;
import model.*;
import repository.Repositories.*;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcRepositories {
    private JdbcRepositories() {}

    // ================= 1. PRODUCT =================
    public static class JdbcProductRepository extends JdbcRepository<Product, String> implements ProductRepository {
        public JdbcProductRepository() {
            super("product", "id");
        }

        @Override
        protected Product mapRow(ResultSet rs) throws SQLException {
            return new Product(
                    rs.getString("id"),
                    rs.getString("name"),
                    rs.getString("product_group"),
                    Unit.valueOf(rs.getString("unit")),
                    rs.getInt("min_stock"),
                    rs.getInt("stock"),
                    rs.getDouble("last_import_price")
            );
        }

        @Override
        public void insert(Product p) {
            String sql = "INSERT INTO product (id, name, product_group, unit, min_stock, stock, last_import_price) VALUES (?, ?, ?, ?, ?, ?, ?)";
            execute(sql, p.getId(), p.getName(), p.getGroup(), p.getUnit().name(), p.getMinStock(), p.getStock(), p.getLastImportPrice());
        }

        @Override
        public boolean update(Product p) {
            String sql = "UPDATE product SET name = ?, product_group = ?, unit = ?, min_stock = ?, last_import_price = ? WHERE id = ?";
            return execute(sql, p.getName(), p.getGroup(), p.getUnit().name(), p.getMinStock(), p.getLastImportPrice(), p.getId()) > 0;
        }

        @Override
        public Page<Product> search(ProductCriteria c, int page, int size) {
            SqlFilter filter = new SqlFilter();
            if (c != null) {
                if (c.keyword() != null && !c.keyword().isBlank()) {
                    String kw = "%" + c.keyword().trim() + "%";
                    filter.add("(p.id LIKE ? OR p.name LIKE ?)", kw, kw);
                }
                if (c.group() != null && !c.group().isBlank()) {
                    filter.add("p.product_group = ?", c.group().trim());
                }
                if (c.unit() != null) {
                    filter.add("p.unit = ?", c.unit().name());
                }
                if (c.belowMinOnly()) {
                    filter.add("p.stock < p.min_stock");
                }
            }

            ProductSort sort = (c != null && c.sort() != null) ? c.sort() : ProductSort.NAME;
            String where = filter.whereClause();
            Object[] params = filter.params().toArray();

            long total = count("SELECT COUNT(*) FROM product p" + where, params);
            int validSize = Math.max(1, size);
            int validPage = Math.max(1, page);
            int offset = (validPage - 1) * validSize;

            String sql = "SELECT p.* FROM product p" + where +
                         " ORDER BY " + sort.getSql() +
                         " OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

            try (Connection con = DBConnect.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                int nextIdx = filter.bind(ps, 1);
                ps.setInt(nextIdx++, offset);
                ps.setInt(nextIdx, validSize);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Product> items = new ArrayList<>();
                    while (rs.next()) items.add(mapRow(rs));
                    return new Page<>(items, validPage, validSize, total);
                }
            } catch (SQLException e) {
                throw new DataAccessException("Lỗi tìm kiếm hàng hóa", e);
            }
        }
    }

    // ================= 2. SUPPLIER =================
    public static class JdbcSupplierRepository extends JdbcRepository<Supplier, String> implements SupplierRepository {
        public JdbcSupplierRepository() {
            super("supplier", "id");
        }

        @Override
        protected Supplier mapRow(ResultSet rs) throws SQLException {
            return new Supplier(
                    rs.getString("id"),
                    rs.getString("name"),
                    rs.getString("phone"),
                    rs.getString("address")
            );
        }

        @Override
        public void insert(Supplier s) {
            execute("INSERT INTO supplier (id, name, phone, address) VALUES (?, ?, ?, ?)",
                    s.getId(), s.getName(), s.getPhone(), s.getAddress());
        }

        @Override
        public boolean update(Supplier s) {
            return execute("UPDATE supplier SET name = ?, phone = ?, address = ? WHERE id = ?",
                    s.getName(), s.getPhone(), s.getAddress(), s.getId()) > 0;
        }
    }

    // ================= 3. VOUCHER =================
    public static class JdbcVoucherRepository extends JdbcRepository<Voucher, String> implements VoucherRepository {
        public JdbcVoucherRepository() {
            super("voucher", "id");
        }

        @Override
        protected Voucher mapRow(ResultSet rs) throws SQLException {
            Timestamp compTs = rs.getTimestamp("completed_at");
            return new Voucher(
                    rs.getString("id"),
                    VoucherType.valueOf(rs.getString("type")),
                    rs.getString("supplier_id"),
                    rs.getString("customer_name"),
                    rs.getString("created_by"),
                    rs.getTimestamp("created_at").toLocalDateTime(),
                    compTs != null ? compTs.toLocalDateTime() : null,
                    VoucherStatus.valueOf(rs.getString("status")),
                    rs.getString("note")
            );
        }

        private void loadLines(Connection con, Voucher v) throws SQLException {
            String sql = "SELECT product_id, quantity, unit_price FROM voucher_line WHERE voucher_id = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, v.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        v.getLines().add(new VoucherLine(
                                rs.getString("product_id"),
                                rs.getInt("quantity"),
                                rs.getDouble("unit_price")
                        ));
                    }
                }
            }
        }

        @Override
        public List<Voucher> findAll() {
            List<Voucher> list = super.findAll();
            try (Connection con = DBConnect.getConnection()) {
                for (Voucher v : list) loadLines(con, v);
            } catch (SQLException e) {
                throw new DataAccessException("Lỗi tải chi tiết phiếu", e);
            }
            return list;
        }

        @Override
        public Optional<Voucher> findById(String id) {
            Optional<Voucher> opt = super.findById(id);
            if (opt.isPresent()) {
                try (Connection con = DBConnect.getConnection()) {
                    loadLines(con, opt.get());
                } catch (SQLException e) {
                    throw new DataAccessException("Lỗi tải chi tiết phiếu " + id, e);
                }
            }
            return opt;
        }

        @Override
        public void insert(Voucher v) {
            String sqlV = "INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status, note) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
            String sqlL = "INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
            try (Connection con = DBConnect.getConnection()) {
                con.setAutoCommit(false);
                try {
                    try (PreparedStatement ps = con.prepareStatement(sqlV)) {
                        ps.setString(1, v.getId());
                        ps.setString(2, v.getType().name());
                        ps.setString(3, v.getSupplierId());
                        ps.setString(4, v.getCustomerName());
                        ps.setString(5, v.getCreatedBy());
                        ps.setTimestamp(6, Timestamp.valueOf(v.getCreatedAt()));
                        ps.setTimestamp(7, v.getCompletedAt() != null ? Timestamp.valueOf(v.getCompletedAt()) : null);
                        ps.setString(8, v.getStatus().name());
                        ps.setString(9, v.getNote());
                        ps.executeUpdate();
                    }
                    if (!v.getLines().isEmpty()) {
                        try (PreparedStatement psL = con.prepareStatement(sqlL)) {
                            for (VoucherLine l : v.getLines()) {
                                psL.setString(1, v.getId());
                                psL.setString(2, l.getProductId());
                                psL.setInt(3, l.getQuantity());
                                psL.setDouble(4, l.getUnitPrice());
                                psL.addBatch();
                            }
                            psL.executeBatch();
                        }
                    }
                    con.commit();
                } catch (SQLException e) {
                    con.rollback();
                    throw e;
                }
            } catch (SQLException e) {
                throw new DataAccessException("Lỗi thêm phiếu " + v.getId(), e);
            }
        }

        @Override
        public boolean update(Voucher v) {
            return execute("UPDATE voucher SET note = ?, status = ?, completed_at = ? WHERE id = ?",
                    v.getNote(), v.getStatus().name(),
                    v.getCompletedAt() != null ? Timestamp.valueOf(v.getCompletedAt()) : null,
                    v.getId()) > 0;
        }

        @Override
        public void saveLines(Voucher v) {
            String delSql = "DELETE FROM voucher_line WHERE voucher_id = ?";
            String insSql = "INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
            try (Connection con = DBConnect.getConnection()) {
                con.setAutoCommit(false);
                try {
                    try (PreparedStatement psDel = con.prepareStatement(delSql)) {
                        psDel.setString(1, v.getId());
                        psDel.executeUpdate();
                    }
                    try (PreparedStatement psIns = con.prepareStatement(insSql)) {
                        for (VoucherLine l : v.getLines()) {
                            psIns.setString(1, v.getId());
                            psIns.setString(2, l.getProductId());
                            psIns.setInt(3, l.getQuantity());
                            psIns.setDouble(4, l.getUnitPrice());
                            psIns.addBatch();
                        }
                        psIns.executeBatch();
                    }
                    con.commit();
                } catch (SQLException e) {
                    con.rollback();
                    throw e;
                }
            } catch (SQLException e) {
                throw new DataAccessException("Lỗi lưu dòng phiếu " + v.getId(), e);
            }
        }

        @Override
        public void complete(String voucherId) throws BusinessException {
            Voucher v = findById(voucherId)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy phiếu: " + voucherId));
            if (v.getStatus() != VoucherStatus.DRAFT) {
                throw new BusinessException("Chỉ được hoàn tất phiếu ở trạng thái Nháp.");
            }
            if (v.getLines().isEmpty()) {
                throw new BusinessException("Phiếu phải có ít nhất 1 dòng hàng hóa.");
            }
            if (v.getType() == VoucherType.IMPORT && (v.getSupplierId() == null || v.getSupplierId().isBlank())) {
                throw new BusinessException("Phiếu nhập bắt buộc phải có nhà cung cấp.");
            }

            try (Connection con = DBConnect.getConnection()) {
                con.setAutoCommit(false);
                try {
                    LocalDateTime now = LocalDateTime.now();
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE voucher SET status = 'COMPLETED', completed_at = ? WHERE id = ? AND status = 'DRAFT'")) {
                        ps.setTimestamp(1, Timestamp.valueOf(now));
                        ps.setString(2, voucherId);
                        if (ps.executeUpdate() == 0) {
                            throw new BusinessException("Phiếu không ở trạng thái Nháp.");
                        }
                    }

                    applyStock(con, v, 1);

                    if (v.getType() == VoucherType.IMPORT) {
                        try (PreparedStatement psPrice = con.prepareStatement(
                                "UPDATE product SET last_import_price = ? WHERE id = ?")) {
                            for (VoucherLine l : v.getLines()) {
                                psPrice.setDouble(1, l.getUnitPrice());
                                psPrice.setString(2, l.getProductId());
                                psPrice.addBatch();
                            }
                            psPrice.executeBatch();
                        }
                    }

                    con.commit();
                } catch (BusinessException | SQLException e) {
                    con.rollback();
                    if (e instanceof BusinessException be) throw be;
                    throw new DataAccessException("Lỗi transaction hoàn tất phiếu " + voucherId, e);
                }
            } catch (SQLException e) {
                throw new DataAccessException("Lỗi kết nối CSDL khi hoàn tất phiếu", e);
            }
        }

        @Override
        public void cancel(String voucherId) throws BusinessException {
            Voucher v = findById(voucherId)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy phiếu: " + voucherId));
            if (v.getStatus() != VoucherStatus.COMPLETED) {
                throw new BusinessException("Chỉ được hủy phiếu đã hoàn tất.");
            }

            try (Connection con = DBConnect.getConnection()) {
                con.setAutoCommit(false);
                try {
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE voucher SET status = 'CANCELLED' WHERE id = ? AND status = 'COMPLETED'")) {
                        ps.setString(1, voucherId);
                        if (ps.executeUpdate() == 0) {
                            throw new BusinessException("Phiếu không ở trạng thái Hoàn tất.");
                        }
                    }

                    applyStock(con, v, -1);

                    con.commit();
                } catch (BusinessException | SQLException e) {
                    con.rollback();
                    if (e instanceof BusinessException be) throw be;
                    throw new DataAccessException("Lỗi transaction hủy phiếu " + voucherId, e);
                }
            } catch (SQLException e) {
                throw new DataAccessException("Lỗi kết nối CSDL khi hủy phiếu", e);
            }
        }

        // direction = 1 (complete), direction = -1 (cancel)
        private void applyStock(Connection con, Voucher v, int direction) throws SQLException, BusinessException {
            String sql = "UPDATE product SET stock = stock + ? WHERE id = ? AND stock + ? >= 0";
            List<VoucherLine> lines = v.getLines();
            int[] results;
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                for (VoucherLine l : lines) {
                    int delta = direction * v.getType().sign() * l.getQuantity();
                    ps.setInt(1, delta);
                    ps.setString(2, l.getProductId());
                    ps.setInt(3, delta);
                    ps.addBatch();
                }
                results = ps.executeBatch();
            }

            // Kiểm tra từng phần tử của executeBatch(): = 0 nghĩa là stock + delta < 0
            List<String> failed = new ArrayList<>();
            InsufficientStockException firstEx = null;
            for (int i = 0; i < results.length; i++) {
                if (results[i] == 0) {
                    VoucherLine l = lines.get(i);
                    int needed = Math.abs(direction * v.getType().sign() * l.getQuantity());
                    int curStock = queryCurrentStock(con, l.getProductId());
                    if (firstEx == null) {
                        firstEx = new InsufficientStockException(l.getProductId(), curStock, needed);
                    }
                    failed.add(String.format("%s (tồn %d, cần %d)", l.getProductId(), curStock, needed));
                }
            }
            if (!failed.isEmpty()) {
                if (failed.size() == 1) throw firstEx;
                throw new BusinessException("Không đủ tồn kho cho các mặt hàng: " + String.join("; ", failed));
            }
        }

        private int queryCurrentStock(Connection con, String productId) throws SQLException {
            try (PreparedStatement ps = con.prepareStatement("SELECT stock FROM product WHERE id = ?")) {
                ps.setString(1, productId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            }
        }

        @Override
        public Page<VoucherView> search(VoucherCriteria c, int page, int size) {
            SqlFilter filter = new SqlFilter();
            if (c != null) {
                if (c.type() != null) filter.add("v.type = ?", c.type().name());
                if (c.supplierId() != null && !c.supplierId().isBlank()) filter.add("v.supplier_id = ?", c.supplierId().trim());
                if (c.from() != null) filter.add("CAST(v.created_at AS DATE) >= ?", Date.valueOf(c.from()));
                if (c.to() != null) filter.add("CAST(v.created_at AS DATE) <= ?", Date.valueOf(c.to()));
                if (c.status() != null) filter.add("v.status = ?", c.status().name());
                if (c.createdBy() != null && !c.createdBy().isBlank()) {
                    filter.add("v.created_by LIKE ?", "%" + c.createdBy().trim() + "%");
                }
            }

            VoucherSort sort = (c != null && c.sort() != null) ? c.sort() : VoucherSort.NEWEST;
            String where = filter.whereClause();
            Object[] params = filter.params().toArray();

            long total = count("SELECT COUNT(*) FROM voucher v" + where, params);
            int validSize = Math.max(1, size);
            int validPage = Math.max(1, page);
            int offset = (validPage - 1) * validSize;

            String sql = """
                    SELECT v.id, v.type, v.created_at,
                           COALESCE(s.name, v.customer_name, N'Kiểm kê') AS partner,
                           v.created_by,
                           COUNT(l.product_id) AS line_count,
                           COALESCE(SUM(l.quantity * l.unit_price), 0) AS total,
                           v.status
                    FROM voucher v
                    LEFT JOIN supplier s ON v.supplier_id = s.id
                    LEFT JOIN voucher_line l ON v.id = l.voucher_id
                    """ + where + """
                    GROUP BY v.id, v.type, v.created_at, s.name, v.customer_name, v.created_by, v.status
                    ORDER BY\s""" + sort.getSql() + """
                    \sOFFSET ? ROWS FETCH NEXT ? ROWS ONLY
                    """;

            try (Connection con = DBConnect.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                int nextIdx = filter.bind(ps, 1);
                ps.setInt(nextIdx++, offset);
                ps.setInt(nextIdx, validSize);
                try (ResultSet rs = ps.executeQuery()) {
                    List<VoucherView> items = new ArrayList<>();
                    while (rs.next()) {
                        items.add(new VoucherView(
                                rs.getString("id"),
                                VoucherType.valueOf(rs.getString("type")),
                                rs.getTimestamp("created_at").toLocalDateTime(),
                                rs.getString("partner"),
                                rs.getString("created_by"),
                                rs.getInt("line_count"),
                                rs.getDouble("total"),
                                VoucherStatus.valueOf(rs.getString("status"))
                        ));
                    }
                    return new Page<>(items, validPage, validSize, total);
                }
            } catch (SQLException e) {
                throw new DataAccessException("Lỗi tìm kiếm phiếu kho", e);
            }
        }

        @Override
        public List<StockCardRow> stockCard(String productId) {
            String sql = """
                    SELECT COALESCE(v.completed_at, v.created_at) AS tx_time,
                           v.id, v.type, l.quantity, l.unit_price,
                           COALESCE(s.name, v.customer_name, N'Kiểm kê') AS partner
                    FROM voucher_line l
                    JOIN voucher v ON l.voucher_id = v.id
                    LEFT JOIN supplier s ON v.supplier_id = s.id
                    WHERE l.product_id = ? AND v.status = 'COMPLETED'
                    ORDER BY COALESCE(v.completed_at, v.created_at) ASC, v.id ASC
                    """;
            try (Connection con = DBConnect.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, productId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<StockCardRow> rows = new ArrayList<>();
                    while (rs.next()) {
                        VoucherType type = VoucherType.valueOf(rs.getString("type"));
                        int change = type.sign() * rs.getInt("quantity");
                        rows.add(new StockCardRow(
                                rs.getTimestamp("tx_time").toLocalDateTime(),
                                rs.getString("id"),
                                type,
                                change,
                                rs.getDouble("unit_price"),
                                rs.getString("partner"),
                                0
                        ));
                    }
                    return rows;
                }
            } catch (SQLException e) {
                throw new DataAccessException("Lỗi truy vấn thẻ kho cho mã " + productId, e);
            }
        }

        @Override
        public boolean existsByProduct(String productId) {
            return count("SELECT COUNT(*) FROM voucher_line WHERE product_id = ?", productId) > 0;
        }

        @Override
        public boolean existsBySupplier(String supplierId) {
            return count("SELECT COUNT(*) FROM voucher WHERE supplier_id = ?", supplierId) > 0;
        }

        @Override
        public String nextId(VoucherType type) {
            String prefix = type.getPrefix() + "-";
            String sql = "SELECT MAX(CAST(SUBSTRING(id, ?, 10) AS INT)) FROM voucher WHERE id LIKE ?";
            long max = count(sql, prefix.length() + 1, prefix + "%");
            return String.format("%s%04d", prefix, max + 1);
        }
    }
}