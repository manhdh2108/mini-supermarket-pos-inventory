package com.pse.minisupermarket.dto.product;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

// DTO phản hồi chi tiết sản phẩm dùng chung cho API 5, 6, 7
public record ProductDetailResponse(
        Long productId,
        String sku,
        String name,
        String category,
        String baseUnit,
        BigDecimal taxRate,
        boolean isTaxInclusive,
        boolean hasExpiry,
        boolean isDiscrete,
        @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal minStockThreshold,
        @JsonInclude(JsonInclude.Include.ALWAYS) Integer expiryWarnDays,
        boolean isActive,
        boolean hasLayers,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<ProductUnitDetailDto> units
) {
    public record ProductUnitDetailDto(
            Long unitId,
            String unitName,
            String barcode,
            BigDecimal conversionFactor,
            BigDecimal salePrice,
            boolean isBase,
            boolean isActive,
            boolean hasSales
    ) {
    }
}
