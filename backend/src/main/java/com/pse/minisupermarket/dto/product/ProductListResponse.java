package com.pse.minisupermarket.dto.product;

import java.math.BigDecimal;
import java.util.List;

// DTO phản hồi cho API 4: danh sách sản phẩm có phân trang
public record ProductListResponse(
        List<ProductSummaryDto> items,
        int page,
        int size,
        long totalItems
) {
    public record ProductSummaryDto(
            Long productId,
            String sku,
            String name,
            String baseUnit,
            boolean isActive,
            List<ProductSummaryUnitDto> units
    ) {
    }

    public record ProductSummaryUnitDto(
            Long unitId,
            String unitName,
            String barcode,
            BigDecimal conversionFactor,
            BigDecimal salePrice,
            boolean isBase,
            boolean isActive
    ) {
    }
}
