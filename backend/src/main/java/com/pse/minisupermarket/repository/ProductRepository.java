package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
