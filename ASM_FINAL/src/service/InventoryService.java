package service;

import annotation.Author;
import exception.BusinessException;
import exception.DuplicateIdException;
import exception.NotFoundException;
import model.Criteria.ProductCriteria;
import model.Page;
import model.Product;
import model.Supplier;
import repository.Repositories.*;

import java.util.List;

@Author(name = "Thành viên 1", task = "Quản lý Hàng hóa & Nhà cung cấp")
public class InventoryService {
    private final ProductRepository productRepo;
    private final SupplierRepository supplierRepo;
    private final VoucherRepository voucherRepo;

    public InventoryService(ProductRepository productRepo, SupplierRepository supplierRepo, VoucherRepository voucherRepo) {
        this.productRepo = productRepo;
        this.supplierRepo = supplierRepo;
        this.voucherRepo = voucherRepo;
    }

    public Product getProduct(String id) throws NotFoundException {
        return productRepo.findById(id.trim().toUpperCase())
                .orElseThrow(() -> new NotFoundException("Hàng hóa", id));
    }

    public void addProduct(Product p) throws DuplicateIdException, BusinessException {
        if (productRepo.existsById(p.getId())) {
            throw new DuplicateIdException("Hàng hóa", p.getId());
        }
        productRepo.insert(p);
    }

    public void updateProduct(Product p) throws NotFoundException {
        if (!productRepo.update(p)) {
            throw new NotFoundException("Hàng hóa", p.getId());
        }
    }

    public void deleteProduct(String id) throws NotFoundException, BusinessException {
        String key = id.trim().toUpperCase();
        if (!productRepo.existsById(key)) {
            throw new NotFoundException("Hàng hóa", key);
        }
        if (voucherRepo.existsByProduct(key)) {
            throw new BusinessException("Không thể xóa hàng hóa đã xuất hiện trong phiếu kho (BR-05).");
        }
        productRepo.deleteById(key);
    }

    public Page<Product> search(ProductCriteria c, int page, int size) {
        return productRepo.search(c, page, size);
    }

    public List<Supplier> allSuppliers() {
        return supplierRepo.findAll();
    }

    public Supplier getSupplier(String id) throws NotFoundException {
        return supplierRepo.findById(id.trim().toUpperCase())
                .orElseThrow(() -> new NotFoundException("Nhà cung cấp", id));
    }

    public void addSupplier(Supplier s) throws DuplicateIdException {
        if (supplierRepo.existsById(s.getId())) {
            throw new DuplicateIdException("Nhà cung cấp", s.getId());
        }
        supplierRepo.insert(s);
    }

    public void updateSupplier(Supplier s) throws NotFoundException {
        if (!supplierRepo.update(s)) {
            throw new NotFoundException("Nhà cung cấp", s.getId());
        }
    }

    public void deleteSupplier(String id) throws NotFoundException, BusinessException {
        String key = id.trim().toUpperCase();
        if (!supplierRepo.existsById(key)) {
            throw new NotFoundException("Nhà cung cấp", key);
        }
        if (voucherRepo.existsBySupplier(key)) {
            throw new BusinessException("Không thể xóa nhà cung cấp đã có phiếu nhập (BR-05).");
        }
        supplierRepo.deleteById(key);
    }
}