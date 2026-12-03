package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.OrderItemLayer;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemLayerRepository extends JpaRepository<OrderItemLayer, Long> {

    @Query("""
            select oil from OrderItemLayer oil
            join fetch oil.importLayer il
            join fetch il.batch
            where oil.orderItem.id in :orderItemIds
            order by oil.id asc""")
    List<OrderItemLayer> findByOrderItemIdInOrderByIdAsc(@Param("orderItemIds") Collection<Long> orderItemIds);
}
