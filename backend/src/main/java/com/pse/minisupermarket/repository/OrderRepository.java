package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.Order;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("select o from Order o join fetch o.cashier where o.idempotencyKey = :key")
    Optional<Order> findByIdempotencyKey(@Param("key") String idempotencyKey);

    @Query("select o from Order o join fetch o.cashier where o.id = :id")
    Optional<Order> findWithCashierById(@Param("id") Long id);
}
