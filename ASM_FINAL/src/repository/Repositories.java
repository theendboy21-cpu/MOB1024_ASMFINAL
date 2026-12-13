package repository;

import exception.BusinessException;
import model.Criteria.*;
import model.*;
import java.util.List;

public final class Repositories {
    private Repositories() {}

    public interface ProductRepository extends GenericRepository<Product, String> {
        Page<Product> search(ProductCriteria criteria, int page, int size);
    }

    public interface SupplierRepository extends GenericRepository<Supplier, String> {
    }

    public interface VoucherRepository extends GenericRepository<Voucher, String> {
        void complete(String voucherId) throws BusinessException;
        void cancel(String voucherId) throws BusinessException;
        void saveLines(Voucher voucher);
        Page<VoucherView> search(VoucherCriteria criteria, int page, int size);
        List<StockCardRow> stockCard(String productId);
        boolean existsByProduct(String productId);
        boolean existsBySupplier(String supplierId);
        String nextId(VoucherType type);
    }
}