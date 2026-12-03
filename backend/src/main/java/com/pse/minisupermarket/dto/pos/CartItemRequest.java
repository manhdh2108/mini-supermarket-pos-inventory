package com.pse.minisupermarket.dto.pos;

import java.math.BigDecimal;

// Một dòng sản phẩm trong giỏ hàng gửi lên từ POS
public record CartItemRequest(
        Long unitId,
        BigDecimal quantity
) {
}
