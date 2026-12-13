import repository.Repositories.*;
import repository.file.FileRepositories.*;
import repository.jdbc.JdbcRepositories.*;
import service.*;
import ui.ConsoleUI;
import ui.Input;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        boolean useDb = false;
        if (args.length > 0 && args[0].equalsIgnoreCase("db")) {
            useDb = true;
        } else if (args.length > 0 && args[0].equalsIgnoreCase("file")) {
            useDb = false;
        } else {
            System.out.println("Chọn chế độ lưu trữ dữ liệu:");
            System.out.println("1. File nhị phân (.dat) - Giai đoạn 1");
            System.out.println("2. SQL Server (warehouse_db) - Giai đoạn 2");
            useDb = Input.integer("Lựa chọn (1/2): ", 1, 2) == 2;
        }

        FileProductRepository fileProdRepo = new FileProductRepository(Path.of("data/products.dat"));
        FileSupplierRepository fileSupRepo = new FileSupplierRepository(Path.of("data/suppliers.dat"));
        FileVoucherRepository fileVouRepo = new FileVoucherRepository(Path.of("data/vouchers.dat"), fileProdRepo, fileSupRepo);

        JdbcProductRepository dbProdRepo = new JdbcProductRepository();
        JdbcSupplierRepository dbSupRepo = new JdbcSupplierRepository();
        JdbcVoucherRepository dbVouRepo = new JdbcVoucherRepository();

        ProductRepository prodRepo;
        SupplierRepository supRepo;
        VoucherRepository vouRepo;

        if (useDb) {
            prodRepo = dbProdRepo;
            supRepo = dbSupRepo;
            vouRepo = dbVouRepo;
        } else {
            SampleData.seed(fileProdRepo, fileSupRepo, fileVouRepo);
            prodRepo = fileProdRepo;
            supRepo = fileSupRepo;
            vouRepo = fileVouRepo;
        }

        InventoryService inventory = new InventoryService(prodRepo, supRepo, vouRepo);
        VoucherService vouchers = new VoucherService(vouRepo, prodRepo, supRepo);
        ReportService reports = new ReportService(vouRepo, prodRepo, supRepo);

        ConsoleUI ui = new ConsoleUI(inventory, vouchers, reports, useDb,
                fileProdRepo, fileSupRepo, fileVouRepo, dbProdRepo, dbSupRepo, dbVouRepo);
        ui.start();
    }
}