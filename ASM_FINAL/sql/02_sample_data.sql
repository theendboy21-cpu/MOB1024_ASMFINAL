-- Dữ liệu mẫu đề tài 6 – cùng kịch bản với SampleData.java, ngày tính theo GETDATE().
-- Tồn kho tính lại từ phiếu đã hoàn tất → thẻ kho khớp tồn. PX-0005 là phiếu nháp để demo.
USE warehouse_db;
GO

INSERT INTO product (id, name, product_group, unit, min_stock) VALUES
('HH001', N'Giấy A4 Double A', N'Giấy', 'REAM', 100),
('HH002', N'Giấy A3 IK Plus', N'Giấy', 'REAM', 10),
('HH003', N'Bút bi Thiên Long', N'Bút', 'BOX', 10),
('HH004', N'Bút dạ quang', N'Bút', 'BOX', 10),
('HH005', N'Bút chì 2B', N'Bút', 'BOX', 10),
('HH006', N'Bìa còng 7cm', N'Bìa hồ sơ', 'PIECE', 20),
('HH007', N'Bìa lá A4', N'Bìa hồ sơ', 'PACK', 20),
('HH008', N'Kẹp giấy', N'Phụ kiện', 'BOX', 10),
('HH009', N'Ghim bấm số 10', N'Phụ kiện', 'BOX', 10),
('HH010', N'Băng keo trong', N'Phụ kiện', 'PIECE', 20),
('HH011', N'Sổ tay A5', N'Sổ', 'PIECE', 20),
('HH012', N'Mực in HP 12A', N'Mực in', 'PIECE', 5);

INSERT INTO supplier (id, name, phone, address) VALUES
('NCC01', N'Công ty Giấy Sài Gòn', '0283456789', N'Q.7, TP.HCM'),
('NCC02', N'Thiên Long Group', '0287654321', N'Q. Tân Bình, TP.HCM'),
('NCC03', N'Văn phòng phẩm Hồng Hà', '0243812345', N'Q. Hoàn Kiếm, Hà Nội'),
('NCC04', N'Phân phối Mực in Việt', '0909123456', N'Q.3, TP.HCM');
GO

DECLARE @today DATETIME2 = CAST(CAST(GETDATE() AS DATE) AS DATETIME2);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PN-0001', 'IMPORT', 'NCC01', NULL, N'Thủ kho Lan', DATEADD(MINUTE, 480, DATEADD(DAY, -40, @today)), DATEADD(MINUTE, 540, DATEADD(DAY, -40, @today)), 'COMPLETED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PN-0001', 'HH001', 200, 65000), ('PN-0001', 'HH002', 50, 120000), ('PN-0001', 'HH011', 100, 15000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PN-0002', 'IMPORT', 'NCC02', NULL, N'Thủ kho Lan', DATEADD(MINUTE, 481, DATEADD(DAY, -38, @today)), DATEADD(MINUTE, 541, DATEADD(DAY, -38, @today)), 'COMPLETED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PN-0002', 'HH003', 60, 45000), ('PN-0002', 'HH004', 30, 60000), ('PN-0002', 'HH005', 40, 25000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PN-0003', 'IMPORT', 'NCC03', NULL, N'Thủ kho Lan', DATEADD(MINUTE, 482, DATEADD(DAY, -35, @today)), DATEADD(MINUTE, 542, DATEADD(DAY, -35, @today)), 'COMPLETED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PN-0003', 'HH006', 80, 35000), ('PN-0003', 'HH007', 100, 20000), ('PN-0003', 'HH008', 50, 8000), ('PN-0003', 'HH009', 50, 10000), ('PN-0003', 'HH010', 60, 12000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PN-0004', 'IMPORT', 'NCC04', NULL, N'Thủ kho Lan', DATEADD(MINUTE, 483, DATEADD(DAY, -30, @today)), DATEADD(MINUTE, 543, DATEADD(DAY, -30, @today)), 'COMPLETED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PN-0004', 'HH012', 20, 1200000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PX-0001', 'EXPORT', NULL, N'Phòng Kế toán', N'Thủ kho Lan', DATEADD(MINUTE, 484, DATEADD(DAY, -25, @today)), DATEADD(MINUTE, 544, DATEADD(DAY, -25, @today)), 'COMPLETED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PX-0001', 'HH001', 50, 65000), ('PX-0001', 'HH003', 10, 45000), ('PX-0001', 'HH008', 5, 8000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PN-0005', 'IMPORT', 'NCC02', NULL, N'Thủ kho Lan', DATEADD(MINUTE, 485, DATEADD(DAY, -20, @today)), DATEADD(MINUTE, 545, DATEADD(DAY, -20, @today)), 'CANCELLED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PN-0005', 'HH005', 10, 25000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PX-0002', 'EXPORT', NULL, N'Phòng Nhân sự', N'Thủ kho Lan', DATEADD(MINUTE, 486, DATEADD(DAY, -18, @today)), DATEADD(MINUTE, 546, DATEADD(DAY, -18, @today)), 'COMPLETED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PX-0002', 'HH001', 40, 65000), ('PX-0002', 'HH006', 20, 35000), ('PX-0002', 'HH011', 30, 15000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PX-0003', 'EXPORT', NULL, N'Phòng Kinh doanh', N'Thủ kho Lan', DATEADD(MINUTE, 487, DATEADD(DAY, -10, @today)), DATEADD(MINUTE, 547, DATEADD(DAY, -10, @today)), 'COMPLETED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PX-0003', 'HH001', 60, 65000), ('PX-0003', 'HH004', 25, 60000), ('PX-0003', 'HH012', 15, 1200000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('KK-0001', 'ADJUST', NULL, NULL, N'Thủ kho Lan', DATEADD(MINUTE, 488, DATEADD(DAY, -5, @today)), DATEADD(MINUTE, 548, DATEADD(DAY, -5, @today)), 'COMPLETED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('KK-0001', 'HH003', -2, 45000), ('KK-0001', 'HH009', -1, 10000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PX-0004', 'EXPORT', NULL, N'Phòng IT', N'Thủ kho Lan', DATEADD(MINUTE, 489, DATEADD(DAY, -3, @today)), DATEADD(MINUTE, 549, DATEADD(DAY, -3, @today)), 'COMPLETED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PX-0004', 'HH012', 3, 1200000), ('PX-0004', 'HH010', 10, 12000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PN-0006', 'IMPORT', 'NCC01', NULL, N'Thủ kho Lan', DATEADD(MINUTE, 490, DATEADD(DAY, -2, @today)), DATEADD(MINUTE, 550, DATEADD(DAY, -2, @today)), 'COMPLETED');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PN-0006', 'HH001', 100, 66000);
INSERT INTO voucher (id, type, supplier_id, customer_name, created_by, created_at, completed_at, status) VALUES ('PX-0005', 'EXPORT', NULL, N'Phòng Hành chính', N'Thủ kho Lan', DATEADD(MINUTE, 491, DATEADD(DAY, -0, @today)), NULL, 'DRAFT');
INSERT INTO voucher_line (voucher_id, product_id, quantity, unit_price) VALUES ('PX-0005', 'HH001', 20, 66000), ('PX-0005', 'HH002', 5, 120000);

-- tồn kho = cộng dồn các phiếu đã hoàn tất (xuất mang dấu −)
UPDATE p SET stock = ISNULL(x.qty, 0)
FROM product p LEFT JOIN (SELECT l.product_id, SUM(CASE WHEN v.type = 'EXPORT' THEN -l.quantity ELSE l.quantity END) AS qty
                          FROM voucher_line l JOIN voucher v ON v.id = l.voucher_id
                          WHERE v.status = 'COMPLETED' GROUP BY l.product_id) x ON x.product_id = p.id;
-- giá nhập gần nhất = đơn giá của phiếu nhập hoàn tất mới nhất
UPDATE p SET last_import_price = x.unit_price
FROM product p CROSS APPLY (SELECT TOP 1 l.unit_price FROM voucher_line l JOIN voucher v ON v.id = l.voucher_id
                            WHERE l.product_id = p.id AND v.type = 'IMPORT' AND v.status = 'COMPLETED'
                            ORDER BY v.completed_at DESC) x;
GO

SELECT 'product' AS bang, COUNT(*) AS so_dong FROM product UNION ALL SELECT 'supplier', COUNT(*) FROM supplier
UNION ALL SELECT 'voucher', COUNT(*) FROM voucher UNION ALL SELECT 'voucher_line', COUNT(*) FROM voucher_line;
