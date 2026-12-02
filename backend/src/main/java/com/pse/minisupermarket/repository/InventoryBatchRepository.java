package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.InventoryBatch;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface InventoryBatchRepository extends JpaRepository<InventoryBatch, Long> {

    // Khóa lô theo (productId, batchCode) khi nhập kho để kiểm tra trùng HSD an toàn đồng thời
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @Query("select b from InventoryBatch b where b.product.id = :productId and b.batchCode = :batchCode")
    Optional<InventoryBatch> findForUpdateByProductIdAndBatchCode(
            @Param("productId") Long productId,
            @Param("batchCode") String batchCode
    );
}
