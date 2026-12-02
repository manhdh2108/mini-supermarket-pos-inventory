package com.pse.minisupermarket.dto.pos;

import java.util.List;

// DTO yêu cầu tính tiền tạm tính cho giỏ hàng (API 12)
public record QuoteOrderRequest(
        List<CartItemRequest> items
) {
}
