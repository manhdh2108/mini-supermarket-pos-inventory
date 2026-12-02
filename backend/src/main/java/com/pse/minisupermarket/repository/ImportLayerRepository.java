package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.ImportLayer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportLayerRepository extends JpaRepository<ImportLayer, Long> {

    // Kiểm tra sản phẩm đã có lớp nhập hay chưa (phục vụ khóa trường FIELD_LOCKED)
    boolean existsByBatchProductId(Long productId);
}
