package com.pse.minisupermarket.dto.product;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// DTO phản hồi cho API 3: tra mã vạch và lô đề nghị
public record ProductLookupResponse(
        Long productId,
        String sku,
        String name,
        String baseUnit,
        boolean hasExpiry,
        boolean isDiscrete,
        BigDecimal taxRate,
        boolean isTaxInclusive,
        LookupUnitDto unit,
        BigDecimal sellableBaseQty,
        List<SuggestedLotDto> suggestedLots,
        boolean enoughStock
) {
    public record LookupUnitDto(
            Long unitId,
            String unitName,
            String barcode,
            BigDecimal conversionFactor,
            BigDecimal salePrice
    ) {
    }

    public record SuggestedLotDto(
            Long importLayerId,
            String batchCode,
            @JsonInclude(JsonInclude.Include.ALWAYS) LocalDate expiryDate,
            boolean nearExpiry,
            BigDecimal baseQty
    ) {
    }
}
