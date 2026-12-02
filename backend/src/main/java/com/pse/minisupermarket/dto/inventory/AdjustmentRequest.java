package com.pse.minisupermarket.dto.inventory;

import java.math.BigDecimal;

// DTO yêu cầu điều chỉnh tồn trực tiếp trên một lớp nhập (API 11 - Quản lý)
public record AdjustmentRequest(
        Long importLayerId,
        BigDecimal qtyChange,
        String reason
) {
}
