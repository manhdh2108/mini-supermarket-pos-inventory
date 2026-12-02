package com.pse.minisupermarket.dto.pos;

import com.pse.minisupermarket.dto.pos.OrderResponse.CashierDto;
import com.pse.minisupermarket.dto.pos.OrderResponse.OrderLineDto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

// DTO phản hồi xem hóa đơn (API 14): cấu trúc giống API 13, thêm storeName và printedAt
public record OrderReceiptResponse(
        String storeName,
        OffsetDateTime printedAt,
        Long orderId,
        String orderCode,
        LocalDate businessDate,
        OffsetDateTime createdAt,
        CashierDto cashier,
        String paymentMethod,
        List<OrderLineDto> items,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        BigDecimal cashReceived,
        BigDecimal changeAmount
) {
    public static OrderReceiptResponse from(OrderResponse order, String storeName, OffsetDateTime printedAt) {
        return new OrderReceiptResponse(
                storeName,
                printedAt,
                order.orderId(),
                order.orderCode(),
                order.businessDate(),
                order.createdAt(),
                order.cashier(),
                order.paymentMethod(),
                order.items(),
                order.subtotal(),
                order.discountAmount(),
                order.taxAmount(),
                order.totalAmount(),
                order.cashReceived(),
                order.changeAmount()
        );
    }
}
