package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.OrderItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @Query("""
            select oi from OrderItem oi
            join fetch oi.product
            join fetch oi.unit
            where oi.order.id = :orderId
            order by oi.lineNo asc""")
    List<OrderItem> findByOrderIdOrderByLineNoAsc(@Param("orderId") Long orderId);
}
