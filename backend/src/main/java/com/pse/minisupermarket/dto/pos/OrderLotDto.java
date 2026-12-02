package com.pse.minisupermarket.dto.pos;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDate;

// Thông tin lô đề nghị (API 12) hoặc lô đã trừ (API 13, 14) - không chứa giá vốn
public record OrderLotDto(
        Long importLayerId,
        String batchCode,
        @JsonInclude(JsonInclude.Include.ALWAYS) LocalDate expiryDate,
        BigDecimal baseQty
) {
}
