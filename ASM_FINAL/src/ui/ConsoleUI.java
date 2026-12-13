package ui;

import annotation.Author;
import model.Criteria.*;
import model.*;
import repository.Repositories.*;
import service.*;

import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.IntFunction;

public class ConsoleUI {
    private final InventoryService inventory;
    private final VoucherService vouchers;
    private final ReportService reports;
    private final boolean isDbMode;
    private final ProductRepository fileProdRepo;
    private final SupplierRepository fileSupRepo;
    private final VoucherRepository fileVouRepo;
    private final ProductRepository dbProdRepo;
    private final SupplierRepository dbSupRepo;
    private final VoucherRepository dbVouRepo;

    @FunctionalInterface
    private interface Action {
        void run() throws Exception;
    }

    public ConsoleUI(InventoryService inventory, VoucherService vouchers, ReportService reports, boolean isDbMode,
                     ProductRepository fileProdRepo, SupplierRepository fileSupRepo, VoucherRepository fileVouRepo,
                     ProductRepository dbProdRepo, SupplierRepository dbSupRepo, VoucherRepository dbVouRepo) {
        this.inventory = inventory;
        this.vouchers = vouchers;
        this.reports = reports;
        this.isDbMode = isDbMode;
        this.fileProdRepo = fileProdRepo;
        this.fileSupRepo = fileSupRepo;
        this.fileVouRepo = fileVouRepo;
        this.dbProdRepo = dbProdRepo;
        this.dbSupRepo = dbSupRepo;
        this.dbVouRepo = dbVouRepo;
    }

    private void run(Action action) {
        try {
            action.run();
        } catch (Exception e) {
            System.out.println("  [LỖI] " + e.getMessage());
        }
    }

    public void start() {
        while (true) {
            System.out.println("\n================ QUẢN LÝ KHO VĂN PHÒNG PHẨM (" + (isDbMode ? "SQL SERVER" : "FILE") + ") ================");
            System.out.println("1. Quản lý Hàng hóa");
            System.out.println("2. Quản lý Nhà cung cấp");
            System.out.println("3. Lập & Xử lý Phiếu (Nhập / Xuất / Kiểm kê)");
            System.out.println("4. Xem Thẻ kho mặt hàng");
            System.out.println("5. Báo cáo & Thống kê");
            System.out.println("6. Chuyển dữ liệu File -> SQL Server (FR-13)");
            System.out.println("7. Thông tin nhóm phát triển (@Author)");
            System.out.println("0. Thoát");

            int choice = Input.integer("Chọn chức năng: ", 0, 7);
            switch (choice) {
                case 1 -> productMenu();
                case 2 -> supplierMenu();
                case 3 -> voucherMenu();
                case 4 -> run(this::showStockCard);
                case 5 -> reportMenu();
                case 6 -> run(this::migrateData);
                case 7 -> printAuthors();
                case 0 -> {
                    System.out.println("Đã thoát chương trình.");
                    return;
                }
            }
        }
    }

    private void productMenu() {
        while (true) {
            System.out.println("\n--- QUẢN LÝ HÀNG HÓA ---");
            System.out.println("1. Tìm kiếm & Xem danh sách (Phân trang)");
            System.out.println("2. Thêm hàng hóa mới");
            System.out.println("3. Sửa thông tin hàng hóa");
            System.out.println("4. Xóa hàng hóa");
            System.out.println("0. Quay lại");
            int c = Input.integer("Chọn: ", 0, 4);
            if (c == 0) return;

            run(() -> {
                switch (c) {
                    case 1 -> {
                        String kw = Input.optional("Từ khóa (mã/tên, Enter bỏ qua): ");
                        String grp = Input.optional("Nhóm hàng (Enter bỏ qua): ");
                        Unit u = Input.chooseOptional("Đơn vị tính: ", Unit.class);
                        boolean below = Input.confirm("Chỉ lọc hàng dưới mức tồn tối thiểu?");
                        ProductSort sort = Input.choose("Sắp xếp theo: ", ProductSort.class);
                        ProductCriteria criteria = new ProductCriteria(kw, grp, u, below, sort);
                        pager(p -> inventory.search(criteria, p, 5));
                    }
                    case 2 -> {
                        String id = Input.required("Mã hàng (VD: HH013): ");
                        String name = Input.required("Tên hàng: ");
                        String group = Input.required("Nhóm hàng: ");
                        Unit unit = Input.choose("Đơn vị tính: ", Unit.class);
                        int min = Input.integer("Mức tồn tối thiểu: ", 0, 100000);
                        Product p = new Product(id, name, group, unit, min, 0, 0);
                        inventory.addProduct(p);
                        System.out.println("  -> Đã thêm hàng hóa thành công!");
                    }
                    case 3 -> {
                        Product p = inventory.getProduct(Input.required("Nhập mã hàng cần sửa: "));
                        System.out.println("Hiện tại: " + p);
                        String name = Input.optional("Tên mới (Enter giữ nguyên): ");
                        if (name != null) p.setName(name);
                        String grp = Input.optional("Nhóm mới (Enter giữ nguyên): ");
                        if (grp != null) p.setGroup(grp);
                        Integer min = Input.optionalInt("Tồn tối thiểu mới (Enter giữ nguyên): ", 0, 100000);
                        if (min != null) p.setMinStock(min);
                        inventory.updateProduct(p);
                        System.out.println("  -> Cập nhật thành công!");
                    }
                    case 4 -> {
                        String id = Input.required("Nhập mã hàng cần xóa: ");
                        inventory.deleteProduct(id);
                        System.out.println("  -> Đã xóa hàng hóa.");
                    }
                }
            });
        }
    }

    private void supplierMenu() {
        while (true) {
            System.out.println("\n--- QUẢN LÝ NHÀ CUNG CẤP ---");
            System.out.println("1. Danh sách nhà cung cấp");
            System.out.println("2. Thêm nhà cung cấp");
            System.out.println("3. Sửa nhà cung cấp");
            System.out.println("4. Xóa nhà cung cấp");
            System.out.println("0. Quay lại");
            int c = Input.integer("Chọn: ", 0, 4);
            if (c == 0) return;

            run(() -> {
                switch (c) {
                    case 1 -> inventory.allSuppliers().forEach(System.out::println);
                    case 2 -> {
                        String id = Input.required("Mã NCC (VD: NCC05): ");
                        String name = Input.required("Tên NCC: ");
                        String phone = Input.optional("SĐT (10-11 số): ");
                        String addr = Input.optional("Địa chỉ: ");
                        inventory.addSupplier(new Supplier(id, name, phone, addr));
                        System.out.println("  -> Thêm NCC thành công!");
                    }
                    case 3 -> {
                        Supplier s = inventory.getSupplier(Input.required("Mã NCC cần sửa: "));
                        String name = Input.optional("Tên mới: ");
                        if (name != null) s.setName(name);
                        String phone = Input.optional("SĐT mới: ");
                        if (phone != null) s.setPhone(phone);
                        String addr = Input.optional("Địa chỉ mới: ");
                        if (addr != null) s.setAddress(addr);
                        inventory.updateSupplier(s);
                        System.out.println("  -> Cập nhật NCC thành công!");
                    }
                    case 4 -> {
                        inventory.deleteSupplier(Input.required("Mã NCC cần xóa: "));
                        System.out.println("  -> Đã xóa NCC.");
                    }
                }
            });
        }
    }

    private void voucherMenu() {
        while (true) {
            System.out.println("\n--- QUẢN LÝ PHIẾU KHO ---");
            System.out.println("1. Tìm kiếm & Xem danh sách phiếu (Phân trang)");
            System.out.println("2. Lập phiếu Nhập / Xuất (Nháp)");
            System.out.println("3. Thêm / Sửa / Xóa dòng hàng trong phiếu Nháp");
            System.out.println("4. Hoàn tất phiếu (Chốt tồn kho)");
            System.out.println("5. Hủy phiếu đã hoàn tất (Đảo tồn kho)");
            System.out.println("6. Kiểm kê nhóm hàng (Tự động tạo & chốt phiếu)");
            System.out.println("7. Xuất phiếu ra file HTML để in");
            System.out.println("0. Quay lại");
            int c = Input.integer("Chọn: ", 0, 7);
            if (c == 0) return;

            run(() -> {
                switch (c) {
                    case 1 -> {
                        VoucherType type = Input.chooseOptional("Loại phiếu: ", VoucherType.class);
                        VoucherStatus status = Input.chooseOptional("Trạng thái: ", VoucherStatus.class);
                        String supId = Input.optional("Mã NCC (Enter bỏ qua): ");
                        VoucherSort sort = Input.choose("Sắp xếp: ", VoucherSort.class);
                        VoucherCriteria vc = new VoucherCriteria(type, supId, null, null, status, null, sort);
                        pager(p -> vouchers.search(vc, p, 5));
                    }
                    case 2 -> {
                        System.out.println("Chọn loại phiếu: 1. Nhập kho | 2. Xuất kho");
                        int t = Input.integer("Chọn: ", 1, 2);
                        VoucherType type = (t == 1) ? VoucherType.IMPORT : VoucherType.EXPORT;
                        String supId = (type == VoucherType.IMPORT) ? Input.required("Mã nhà cung cấp: ") : null;
                        String cus = (type == VoucherType.EXPORT) ? Input.required("Tên khách hàng / bộ phận nhận: ") : null;
                        String by = Input.required("Người lập phiếu: ");
                        String note = Input.optional("Ghi chú: ");
                        Voucher v = vouchers.createDraft(type, supId, cus, by, note);
                        System.out.println("  -> Đã tạo phiếu nháp: " + v.getId());
                        editVoucherLines(v.getId());
                    }
                    case 3 -> editVoucherLines(Input.required("Nhập mã phiếu nháp: "));
                    case 4 -> {
                        String id = Input.required("Nhập mã phiếu cần hoàn tất: ");
                        Voucher v = vouchers.get(id);
                        printVoucherDetail(v);
                        if (Input.confirm("Xác nhận hoàn tất phiếu này?")) {
                            vouchers.complete(id);
                            System.out.println("  -> Hoàn tất phiếu thành công! Tồn kho đã được cập nhật.");
                        }
                    }
                    case 5 -> {
                        String id = Input.required("Nhập mã phiếu đã hoàn tất cần hủy: ");
                        if (Input.confirm("Xác nhận hủy phiếu và đảo ngược tồn kho?")) {
                            vouchers.cancel(id);
                            System.out.println("  -> Đã hủy phiếu và hoàn lại tồn kho.");
                        }
                    }
                    case 6 -> {
                        String grp = Input.required("Nhập tên nhóm hàng cần kiểm kê (VD: Bút, Giấy): ");
                        List<Product> list = vouchers.productsOfGroup(grp);
                        if (list.isEmpty()) {
                            System.out.println("  [!] Không tìm thấy mặt hàng nào thuộc nhóm: " + grp);
                            return;
                        }
                        Map<String, Integer> counted = new LinkedHashMap<>();
                        for (Product p : list) {
                            Integer actual = Input.optionalInt(
                                    String.format("  %s - %s (Tồn hệ thống: %d) -> Thực tế (Enter = khớp): ",
                                            p.getId(), p.getName(), p.getStock()), 0, 1000000);
                            counted.put(p.getId(), actual != null ? actual : p.getStock());
                        }
                        String by = Input.required("Người kiểm kê: ");
                        Voucher kk = vouchers.stocktake(counted, by);
                        if (kk == null) {
                            System.out.println("  -> Kho khớp hoàn toàn, không cần tạo phiếu điều chỉnh.");
                        } else {
                            System.out.println("  -> Đã lập và hoàn tất phiếu kiểm kê: " + kk.getId());
                            printVoucherDetail(kk);
                        }
                    }
                    case 7 -> {
                        String id = Input.required("Nhập mã phiếu cần in HTML: ");
                        Path out = vouchers.exportHtml(id, "export/" + id.toUpperCase() + ".html");
                        System.out.println("  -> Đã xuất file HTML tại: " + out.toAbsolutePath());
                    }
                }
            });
        }
    }

    private void editVoucherLines(String voucherId) throws Exception {
        while (true) {
            Voucher v = vouchers.get(voucherId);
            printVoucherDetail(v);
            System.out.println("1. Thêm / Cộng dồn dòng hàng | 2. Xóa dòng hàng | 0. Xong");
            int c = Input.integer("Chọn: ", 0, 2);
            if (c == 0) break;
            if (c == 1) {
                String pid = Input.required("Mã hàng: ");
                Product p = inventory.getProduct(pid);
                System.out.println("  (Tồn hiện tại: " + p.getStock() + ", Giá nhập gần nhất: " + p.getLastImportPrice() + ")");
                int qty = Input.integer("Số lượng: ", 1, 100000);
                Double price = (v.getType() == VoucherType.IMPORT)
                        ? Input.decimal("Đơn giá nhập: ", 0)
                        : Input.optionalDecimal("Đơn giá xuất (Enter lấy giá nhập gần nhất): ", 0);
                vouchers.setLine(voucherId, pid, qty, price);
            } else {
                String pid = Input.required("Mã hàng cần xóa khỏi phiếu: ");
                vouchers.removeLine(voucherId, pid);
            }
        }
    }

    private void printVoucherDetail(Voucher v) {
        System.out.printf("Phiếu: %s | Loại: %s | Trạng thái: %s | Tổng tiền: %,.0f%n",
                v.getId(), v.getType(), v.getStatus(), v.total());
        for (VoucherLine l : v.getLines()) {
            System.out.printf("   - %s | SL: %d | Đơn giá: %,.0f | Thành tiền: %,.0f%n",
                    l.getProductId(), l.getQuantity(), l.getUnitPrice(), l.amount());
        }
    }

    private void showStockCard() throws Exception {
        String pid = Input.required("Nhập mã hàng cần xem thẻ kho: ");
        Product p = inventory.getProduct(pid);
        List<StockCardRow> rows = vouchers.stockCard(pid);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        System.out.println("\nTHẺ KHO: " + p.getId() + " - " + p.getName());
        System.out.printf("%-16s | %-8s | %-8s | %-20s | %8s | %10s | %8s%n",
                "Thời gian", "Mã phiếu", "Loại", "Đối tác", "Thay đổi", "Đơn giá", "Tồn cuối");
        for (StockCardRow r : rows) {
            System.out.printf("%-16s | %-8s | %-8s | %-20s | %+8d | %,10.0f | %8d%n",
                    r.time().format(fmt), r.voucherId(), r.type(), r.partner(), r.change(), r.unitPrice(), r.balance());
        }
        System.out.println("Tồn kho hiện tại trên hệ thống: " + p.getStock());
    }

    private void reportMenu() {
        System.out.println("\n--- BÁO CÁO & THỐNG KÊ ---");
        System.out.println("1. Hàng dưới mức tồn tối thiểu (TK-01)");
        System.out.println("2. Tổng giá trị tồn kho theo nhóm hàng (TK-02)");
        System.out.println("3. Tổng giá trị nhập/xuất theo tháng (TK-03)");
        System.out.println("4. Top 5 hàng xuất nhiều nhất (TK-04)");
        System.out.println("5. Nhà cung cấp nhập lớn nhất (TK-05)");
        System.out.println("6. Hàng chết (không xuất trong 30 ngày) (TK-06)");
        System.out.println("7. Chênh lệch kiểm kê theo nhóm hàng (TK-07)");
        int c = Input.integer("Chọn báo cáo: ", 1, 7);

        run(() -> {
            switch (c) {
                case 1 -> reports.belowMinimum().forEach(r ->
                        System.out.printf("- %s (%s): Tồn %d / Min %d -> Cần đặt thêm: %d%n",
                                r.product().getId(), r.product().getName(), r.product().getStock(), r.product().getMinStock(), r.need()));
                case 2 -> reports.stockValueByGroup().forEach((g, val) ->
                        System.out.printf("- Nhóm %-15s: %,.0f VNĐ%n", g, val));
                case 3 -> reports.flowByMonth().forEach((ym, map) ->
                        System.out.printf("- Tháng %s: Nhập = %,.0f | Xuất = %,.0f%n",
                                ym, map.getOrDefault(VoucherType.IMPORT, 0.0), map.getOrDefault(VoucherType.EXPORT, 0.0)));
                case 4 -> reports.topExported(5).forEach(e ->
                        System.out.printf("- Mã hàng %s: Đã xuất %d%n", e.getKey(), e.getValue()));
                case 5 -> reports.topSupplier().ifPresentOrElse(
                        e -> System.out.printf("- NCC %s: Tổng nhập %,.0f VNĐ%n", e.getKey(), e.getValue()),
                        () -> System.out.println("Chưa có dữ liệu nhập hàng."));
                case 6 -> reports.deadStock().forEach(System.out::println);
                case 7 -> reports.stocktakeDiffByGroup().forEach((g, val) ->
                        System.out.printf("- Nhóm %-15s: Chênh lệch %,.0f VNĐ%n", g, val));
            }
        });
    }

    private void migrateData() {
        if (!isDbMode) {
            System.out.println("  [!] Vui lòng khởi động ứng dụng ở chế độ SQL Server để sử dụng tính năng chuyển dữ liệu.");
            return;
        }
        MigrationService migration = new MigrationService();
        migration.copy("Supplier", fileSupRepo, dbSupRepo);
        migration.copy("Product", fileProdRepo, dbProdRepo);
        migration.copy("Voucher", fileVouRepo, dbVouRepo);
        System.out.println("Kết quả chuyển dữ liệu:");
        migration.report().forEach(System.out::println);
    }

    private <T> void pager(IntFunction<Page<T>> fetcher) {
        int page = 1;
        while (true) {
            Page<T> p = fetcher.apply(page);
            System.out.printf("%n--- Trang %d / %d (Tổng: %d bản ghi) ---%n", p.page(), Math.max(1, p.totalPages()), p.totalItems());
            p.items().forEach(System.out::println);
            if (p.totalPages() <= 1) break;
            System.out.println("[N] Trang sau | [P] Trang trước | [0] Thoát xem");
            String cmd = Input.line("Chọn: ").toLowerCase();
            if (cmd.equals("n") && page < p.totalPages()) page++;
            else if (cmd.equals("p") && page > 1) page--;
            else if (cmd.equals("0") || cmd.isEmpty()) break;
        }
    }

    private void printAuthors() {
        System.out.println("\n--- DANH SÁCH THÀNH VIÊN PHỤ TRÁCH ---");
        Class<?>[] services = {InventoryService.class, VoucherService.class, ReportService.class, MigrationService.class};
        for (Class<?> clazz : services) {
            Author a = clazz.getAnnotation(Author.class);
            if (a != null) {
                System.out.printf("- %-18s: %s (%s)%n", clazz.getSimpleName(), a.name(), a.task());
            }
        }
    }
}