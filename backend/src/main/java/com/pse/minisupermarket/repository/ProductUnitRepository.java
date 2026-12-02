package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.ProductUnit;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductUnitRepository extends JpaRepository<ProductUnit, Long> {

    List<ProductUnit> findByProductIdOrderByIdAsc(Long productId);

    List<ProductUnit> findByProductIdInOrderByIdAsc(Collection<Long> productIds);

    boolean existsByBarcode(String barcode);

    boolean existsByBarcodeAndIdNot(String barcode, Long id);
}
