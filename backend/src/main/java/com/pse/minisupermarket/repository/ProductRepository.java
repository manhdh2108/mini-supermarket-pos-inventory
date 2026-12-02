package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByIsActiveTrueOrderByIdAsc();

    // Lọc sản phẩm cho API 9 tra tồn kho theo productId hoặc keyword
    @Query("""
            select p from Product p
            where (:productId is null or p.id = :productId)
              and (:keyword is null or :keyword = ''
                   or lower(p.name) like lower(concat('%', :keyword, '%'))
                   or lower(p.sku) like lower(concat('%', :keyword, '%')))
            order by p.id asc""")
    List<Product> findForStockView(
            @Param("productId") Long productId,
            @Param("keyword") String keyword
    );
}
