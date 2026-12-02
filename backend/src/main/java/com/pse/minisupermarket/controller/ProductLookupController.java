package com.pse.minisupermarket.controller;

import com.pse.minisupermarket.dto.product.ProductLookupResponse;
import com.pse.minisupermarket.service.InventoryQueryService;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller cho API 3: tra cứu hàng hóa theo mã vạch (POS và Kho).
 */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductLookupController {

    private final InventoryQueryService inventoryQueryService;

    @GetMapping("/lookup")
    @PreAuthorize("hasAnyRole('CASHIER','WAREHOUSE','MANAGER')")
    public ProductLookupResponse lookup(
            @RequestParam String barcode,
            @RequestParam(defaultValue = "1") BigDecimal quantity
    ) {
        return inventoryQueryService.lookupByBarcode(barcode, quantity);
    }
}
