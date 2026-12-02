package com.pse.minisupermarket.controller;

import com.pse.minisupermarket.dto.product.CreateProductRequest;
import com.pse.minisupermarket.dto.product.ProductDetailResponse;
import com.pse.minisupermarket.dto.product.ProductListResponse;
import com.pse.minisupermarket.dto.product.UpdateProductRequest;
import com.pse.minisupermarket.security.CurrentUser;
import com.pse.minisupermarket.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller quản lý hàng hóa: API 4 (tìm kiếm), API 5 (chi tiết), API 6 (thêm), API 7 (sửa).
 */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @PreAuthorize("hasAnyRole('CASHIER','WAREHOUSE','MANAGER')")
    public ProductListResponse searchProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @AuthenticationPrincipal CurrentUser currentUser
    ) {
        return productService.searchProducts(keyword, page, size, includeInactive, currentUser);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CASHIER','WAREHOUSE','MANAGER')")
    public ProductDetailResponse getProductDetail(@PathVariable Long id) {
        return productService.getProductDetail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MANAGER')")
    public ProductDetailResponse createProduct(
            @RequestBody CreateProductRequest request,
            @AuthenticationPrincipal CurrentUser currentUser
    ) {
        return productService.createProduct(request, currentUser != null ? currentUser.id() : null);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public ProductDetailResponse updateProduct(
            @PathVariable Long id,
            @RequestBody UpdateProductRequest request,
            @AuthenticationPrincipal CurrentUser currentUser
    ) {
        return productService.updateProduct(id, request, currentUser != null ? currentUser.id() : null);
    }
}
