-- Đề tài 6 – Kho hàng nhập – xuất. Chạy file này trước, rồi 02_sample_data.sql.
-- Chạy lại sẽ XÓA và tạo lại database warehouse_db.
USE master;
GO
IF DB_ID('warehouse_db') IS NOT NULL
BEGIN
    ALTER DATABASE warehouse_db SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE warehouse_db;
END
GO
CREATE DATABASE warehouse_db;
GO
USE warehouse_db;
GO

CREATE TABLE product (
    id                VARCHAR(10)    PRIMARY KEY,
    name              NVARCHAR(150)  NOT NULL,
    product_group     NVARCHAR(50)   NOT NULL,
    unit              VARCHAR(10)    NOT NULL CHECK (unit IN ('PIECE', 'BOX', 'REAM', 'PACK')),
    min_stock         INT            NOT NULL DEFAULT 0,
    stock             INT            NOT NULL DEFAULT 0 CHECK (stock >= 0),    -- chốt chặn cuối: không bao giờ âm
    last_import_price DECIMAL(12, 0) NOT NULL DEFAULT 0
);

CREATE TABLE supplier (
    id      VARCHAR(10)   PRIMARY KEY,
    name    NVARCHAR(150) NOT NULL,
    phone   VARCHAR(15),
    address NVARCHAR(200)
);

CREATE TABLE voucher (
    id            VARCHAR(20)   PRIMARY KEY,           -- PN-0001, PX-0001, KK-0001
    type          VARCHAR(10)   NOT NULL CHECK (type IN ('IMPORT', 'EXPORT', 'ADJUST')),
    supplier_id   VARCHAR(10)   NULL REFERENCES supplier(id),
    customer_name NVARCHAR(150) NULL,
    created_by    NVARCHAR(100) NOT NULL,
    created_at    DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    completed_at  DATETIME2     NULL,
    status        VARCHAR(10)   NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'COMPLETED', 'CANCELLED')),
    note          NVARCHAR(300),
    CHECK (type <> 'IMPORT' OR supplier_id IS NOT NULL)   -- phiếu nhập bắt buộc có NCC
);

CREATE TABLE voucher_line (
    voucher_id VARCHAR(20)    NOT NULL REFERENCES voucher(id),
    product_id VARCHAR(10)    NOT NULL REFERENCES product(id),
    quantity   INT            NOT NULL CHECK (quantity <> 0),
    unit_price DECIMAL(12, 0) NOT NULL DEFAULT 0,
    PRIMARY KEY (voucher_id, product_id)
);
GO
