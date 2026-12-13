package service;

import model.*;
import repository.Repositories.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class SampleData {
    private SampleData() {}

    public static void seed(ProductRepository pRepo, SupplierRepository sRepo, VoucherRepository vRepo) {
        if (!pRepo.findAll().isEmpty() || !sRepo.findAll().isEmpty()) {
            return;
        }

        sRepo.insert(new Supplier("NCC01", "Công ty Giấy Sài Gòn", "0283456789", "Q.7, TP.HCM"));
        sRepo.insert(new Supplier("NCC02", "Thiên Long Group", "0287654321", "Q. Tân Bình, TP.HCM"));
        sRepo.insert(new Supplier("NCC03", "Văn phòng phẩm Hồng Hà", "0243812345", "Q. Hoàn Kiếm, Hà Nội"));
        sRepo.insert(new Supplier("NCC04", "Phân phối Mực in Việt", "0909123456", "Q.3, TP.HCM"));

        pRepo.insert(new Product("HH001", "Giấy A4 Double A", "Giấy", Unit.REAM, 100, 0, 0));
        pRepo.insert(new Product("HH002", "Giấy A3 IK Plus", "Giấy", Unit.REAM, 10, 0, 0));
        pRepo.insert(new Product("HH003", "Bút bi Thiên Long", "Bút", Unit.BOX, 10, 0, 0));
        pRepo.insert(new Product("HH004", "Bút dạ quang", "Bút", Unit.BOX, 10, 0, 0));
        pRepo.insert(new Product("HH005", "Bút chì 2B", "Bút", Unit.BOX, 10, 0, 0));
        pRepo.insert(new Product("HH006", "Bìa còng 7cm", "Bìa hồ sơ", Unit.PIECE, 20, 0, 0));
        pRepo.insert(new Product("HH007", "Bìa lá A4", "Bìa hồ sơ", Unit.PACK, 20, 0, 0));
        pRepo.insert(new Product("HH008", "Kẹp giấy", "Phụ kiện", Unit.BOX, 10, 0, 0));
        pRepo.insert(new Product("HH009", "Ghim bấm số 10", "Phụ kiện", Unit.BOX, 10, 0, 0));
        pRepo.insert(new Product("HH010", "Băng keo trong", "Phụ kiện", Unit.PIECE, 20, 0, 0));
        pRepo.insert(new Product("HH011", "Sổ tay A5", "Sổ", Unit.PIECE, 20, 0, 0));
        pRepo.insert(new Product("HH012", "Mực in HP 12A", "Mực in", Unit.PIECE, 5, 0, 0));

        LocalDateTime today = LocalDate.now().atStartOfDay();
        try {
            addVoucher(vRepo, "PN-0001", VoucherType.IMPORT, "NCC01", null, today.minusDays(40).plusMinutes(480), true,
                    new VoucherLine("HH001", 200, 65000), new VoucherLine("HH002", 50, 120000), new VoucherLine("HH011", 100, 15000));
            addVoucher(vRepo, "PN-0002", VoucherType.IMPORT, "NCC02", null, today.minusDays(38).plusMinutes(481), true,
                    new VoucherLine("HH003", 60, 45000), new VoucherLine("HH004", 30, 60000), new VoucherLine("HH005", 40, 25000));
            addVoucher(vRepo, "PN-0003", VoucherType.IMPORT, "NCC03", null, today.minusDays(35).plusMinutes(482), true,
                    new VoucherLine("HH006", 80, 35000), new VoucherLine("HH007", 100, 20000), new VoucherLine("HH008", 50, 8000),
                    new VoucherLine("HH009", 50, 10000), new VoucherLine("HH010", 60, 12000));
            addVoucher(vRepo, "PN-0004", VoucherType.IMPORT, "NCC04", null, today.minusDays(30).plusMinutes(483), true,
                    new VoucherLine("HH012", 20, 1200000));
            addVoucher(vRepo, "PX-0001", VoucherType.EXPORT, null, "Phòng Kế toán", today.minusDays(25).plusMinutes(484), true,
                    new VoucherLine("HH001", 50, 65000), new VoucherLine("HH003", 10, 45000), new VoucherLine("HH008", 5, 8000));
            addVoucher(vRepo, "PX-0002", VoucherType.EXPORT, null, "Phòng Nhân sự", today.minusDays(18).plusMinutes(486), true,
                    new VoucherLine("HH001", 40, 65000), new VoucherLine("HH006", 20, 35000), new VoucherLine("HH011", 30, 15000));
            addVoucher(vRepo, "PX-0003", VoucherType.EXPORT, null, "Phòng Kinh doanh", today.minusDays(10).plusMinutes(487), true,
                    new VoucherLine("HH001", 60, 65000), new VoucherLine("HH004", 25, 60000), new VoucherLine("HH012", 15, 1200000));
            addVoucher(vRepo, "KK-0001", VoucherType.ADJUST, null, null, today.minusDays(5).plusMinutes(488), true,
                    new VoucherLine("HH003", -2, 45000), new VoucherLine("HH009", -1, 10000));
            addVoucher(vRepo, "PX-0004", VoucherType.EXPORT, null, "Phòng IT", today.minusDays(3).plusMinutes(489), true,
                    new VoucherLine("HH012", 3, 1200000), new VoucherLine("HH010", 10, 12000));
            addVoucher(vRepo, "PN-0006", VoucherType.IMPORT, "NCC01", null, today.minusDays(2).plusMinutes(490), true,
                    new VoucherLine("HH001", 100, 66000));
            addVoucher(vRepo, "PX-0005", VoucherType.EXPORT, null, "Phòng Hành chính", today.plusMinutes(491), false,
                    new VoucherLine("HH001", 20, 66000), new VoucherLine("HH002", 5, 120000));
        } catch (Exception e) {
            System.err.println("Lỗi tạo dữ liệu mẫu: " + e.getMessage());
        }
    }

    private static void addVoucher(VoucherRepository repo, String id, VoucherType type, String supId, String cus,
                                   LocalDateTime time, boolean complete, VoucherLine... lines) throws Exception {
        Voucher v = new Voucher(id, type, supId, cus, "Thủ kho Lan", time, null, VoucherStatus.DRAFT, "");
        for (VoucherLine l : lines) v.getLines().add(l);
        repo.insert(v);
        if (complete) repo.complete(id);
    }
}