package com.pse.minisupermarket.dto.product;

import java.math.BigDecimal;
import java.util.List;

// DTO yêu cầu cập nhật sản phẩm (API 7)
public record UpdateProductRequest(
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
        Boolean isActive,
        List<UpdateProductUnitRequest> units
) {
    public record UpdateProductUnitRequest(
            Long unitId,
            String unitName,
            String barcode,
            BigDecimal conversionFactor,
            BigDecimal salePrice,
            Boolean isBase,
            Boolean isActive
    ) {
    }
}
