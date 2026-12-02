package com.pse.minisupermarket.dto.product;

import java.math.BigDecimal;
import java.util.List;

// DTO yêu cầu tạo mới sản phẩm (API 6)
public record CreateProductRequest(
        String sku,
        String name,
        String category,
        String baseUnit,
        BigDecimal taxRate,
        Boolean isTaxInclusive,
        Boolean hasExpiry,
        Boolean isDiscrete,
        BigDecimal minStockThreshold,
        Integer expiryWarnDays,
        List<CreateProductUnitRequest> units
) {
    public record CreateProductUnitRequest(
            String unitName,
            String barcode,
            BigDecimal conversionFactor,
            BigDecimal salePrice,
            Boolean isBase
    ) {
    }
}
