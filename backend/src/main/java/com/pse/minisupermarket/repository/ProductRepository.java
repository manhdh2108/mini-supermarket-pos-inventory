package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    // Tìm kiếm sản phẩm theo tên hoặc SKU, hỗ trợ lọc sản phẩm ngừng bán
    @Query("""
            select p from Product p
            where (:includeInactive = true or p.isActive = true)
              and (:keyword is null or :keyword = ''
                   or lower(p.name) like lower(concat('%', :keyword, '%'))
                   or lower(p.sku) like lower(concat('%', :keyword, '%')))
            order by p.id asc""")
    Page<Product> search(
            @Param("keyword") String keyword,
            @Param("includeInactive") boolean includeInactive,
            Pageable pageable
    );
}
