package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.ProductUnit;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductUnitRepository extends JpaRepository<ProductUnit, Long> {

    List<ProductUnit> findByProductIdOrderByIdAsc(Long productId);

    List<ProductUnit> findByProductIdInOrderByIdAsc(Collection<Long> productIds);

    boolean existsByBarcode(String barcode);

    boolean existsByBarcodeAndIdNot(String barcode, Long id);

    // Tra đơn vị bán kèm thông tin sản phẩm theo mã vạch (không lọc isActive để phân biệt 404 và 422)
    @Query("select u from ProductUnit u join fetch u.product where u.barcode = :barcode")
    Optional<ProductUnit> findWithProductByBarcode(@Param("barcode") String barcode);

    // Tra đơn vị bán kèm thông tin sản phẩm theo unitId
    @Query("select u from ProductUnit u join fetch u.product where u.id = :id")
    Optional<ProductUnit> findWithProductById(@Param("id") Long id);
}
