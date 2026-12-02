package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.BatchStatus;
import com.pse.minisupermarket.entity.ImportLayer;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface ImportLayerRepository extends JpaRepository<ImportLayer, Long> {

    // Kiểm tra sản phẩm đã có lớp nhập hay chưa (phục vụ khóa trường FIELD_LOCKED)
    boolean existsByBatchProductId(Long productId);

    // Khóa các lớp hợp lệ theo thứ tự FEFO (PESSIMISTIC_WRITE, timeout 3000ms) cho chốt đơn POS
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @Query("""
            select l from ImportLayer l join fetch l.batch b
            where b.product.id = :productId and l.availableQty > 0
              and b.status = :active
              and (b.expiryDate is null or b.expiryDate >= :businessDate)
            order by b.expiryDate asc, l.receivedAt asc, l.id asc""")
    List<ImportLayer> lockFefo(
            @Param("productId") Long productId,
            @Param("active") BatchStatus active,
            @Param("businessDate") LocalDate businessDate
    );

    // Khóa các lớp hợp lệ theo thứ tự FIFO (PESSIMISTIC_WRITE, timeout 3000ms) cho chốt đơn POS
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @Query("""
            select l from ImportLayer l join fetch l.batch b
            where b.product.id = :productId and l.availableQty > 0
              and b.status = :active
              and (b.expiryDate is null or b.expiryDate >= :businessDate)
            order by l.receivedAt asc, l.id asc""")
    List<ImportLayer> lockFifo(
            @Param("productId") Long productId,
            @Param("active") BatchStatus active,
            @Param("businessDate") LocalDate businessDate
    );

    // Khóa một lớp nhập theo id để điều chỉnh tồn an toàn đồng thời (timeout 3000ms)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @Query("select l from ImportLayer l join fetch l.batch b join fetch b.product where l.id = :id")
    java.util.Optional<ImportLayer> findForUpdateById(@Param("id") Long id);

    // Lấy danh sách lớp hợp lệ để bán theo thứ tự FEFO (không khóa dòng)
    @Query("""
            select l from ImportLayer l join fetch l.batch b
            where b.product.id = :productId and l.availableQty > 0
              and b.status = :active
              and (b.expiryDate is null or b.expiryDate >= :businessDate)
            order by b.expiryDate asc, l.receivedAt asc, l.id asc""")
    List<ImportLayer> findSellableFefo(
            @Param("productId") Long productId,
            @Param("active") BatchStatus active,
            @Param("businessDate") LocalDate businessDate
    );

    // Lấy danh sách lớp hợp lệ để bán theo thứ tự FIFO (không khóa dòng)
    @Query("""
            select l from ImportLayer l join fetch l.batch b
            where b.product.id = :productId and l.availableQty > 0
              and b.status = :active
              and (b.expiryDate is null or b.expiryDate >= :businessDate)
            order by l.receivedAt asc, l.id asc""")
    List<ImportLayer> findSellableFifo(
            @Param("productId") Long productId,
            @Param("active") BatchStatus active,
            @Param("businessDate") LocalDate businessDate
    );

    // Tổng tồn bán được (ATP) của một sản phẩm theo điều kiện Mục 6.2
    @Query("""
            select coalesce(sum(l.availableQty), 0) from ImportLayer l join l.batch b
            where b.product.id = :productId and l.availableQty > 0
              and b.status = :active
              and (b.expiryDate is null or b.expiryDate >= :businessDate)""")
    BigDecimal sumSellableQty(
            @Param("productId") Long productId,
            @Param("active") BatchStatus active,
            @Param("businessDate") LocalDate businessDate
    );

    // Tổng tồn vật lý của một sản phẩm (mọi lớp, kể cả lô hết hạn)
    @Query("""
            select coalesce(sum(l.availableQty), 0) from ImportLayer l join l.batch b
            where b.product.id = :productId""")
    BigDecimal sumPhysicalQty(@Param("productId") Long productId);

    // Lấy toàn bộ lớp nhập kèm lô của một danh sách sản phẩm (dùng cho API 9 tra tồn & API 10 cảnh báo)
    @Query("""
            select l from ImportLayer l join fetch l.batch b join fetch b.product p
            where p.id in :productIds
            order by l.receivedAt asc, l.id asc""")
    List<ImportLayer> findAllWithBatchByProductIds(@Param("productIds") Collection<Long> productIds);
}
