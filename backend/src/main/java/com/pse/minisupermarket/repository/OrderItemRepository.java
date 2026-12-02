package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.OrderItem;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // Lấy tập unitId đã từng xuất hiện trong hóa đơn (phục vụ khóa conversionFactor)
    @Query("select distinct oi.unit.id from OrderItem oi where oi.unit.id in :unitIds")
    Set<Long> findUnitIdsWithSales(@Param("unitIds") Collection<Long> unitIds);

    @Query("""
            select oi from OrderItem oi
            join fetch oi.product
            join fetch oi.unit
            where oi.order.id = :orderId
            order by oi.lineNo asc""")
    List<OrderItem> findByOrderIdOrderByLineNoAsc(@Param("orderId") Long orderId);
}
