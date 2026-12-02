package com.pse.minisupermarket.controller;

import com.pse.minisupermarket.dto.pos.CompleteOrderRequest;
import com.pse.minisupermarket.dto.pos.OrderReceiptResponse;
import com.pse.minisupermarket.dto.pos.OrderResponse;
import com.pse.minisupermarket.dto.pos.QuoteOrderRequest;
import com.pse.minisupermarket.dto.pos.QuoteOrderResponse;
import com.pse.minisupermarket.security.CurrentUser;
import com.pse.minisupermarket.service.PosOrderService;
import com.pse.minisupermarket.service.PosOrderService.CompletionResult;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller bán hàng POS: API 12 (quote), API 13 (chốt đơn) và API 14 (hóa đơn).
 */
@RestController
@RequestMapping("/api/v1/pos/orders")
@RequiredArgsConstructor
public class PosOrderController {

    private static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";
    private static final String HEADER_IDEMPOTENT_REPLAYED = "Idempotent-Replayed";

    private final PosOrderService posOrderService;

    @PostMapping("/quote")
    @PreAuthorize("hasRole('CASHIER')")
    public QuoteOrderResponse quote(@RequestBody QuoteOrderRequest request) {
        return posOrderService.quote(request);
    }

    @PostMapping("/complete")
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<OrderResponse> complete(
            @RequestHeader(name = HEADER_IDEMPOTENCY_KEY, required = false) String idempotencyKey,
            @RequestBody CompleteOrderRequest request,
            @AuthenticationPrincipal CurrentUser currentUser
    ) {
        try {
            CompletionResult result = posOrderService.complete(idempotencyKey, request, currentUser.id());
            if (result.replayed()) {
                return ResponseEntity.ok()
                        .header(HEADER_IDEMPOTENT_REPLAYED, "true")
                        .body(result.response());
            }
            return ResponseEntity.status(HttpStatus.CREATED).body(result.response());
        } catch (DataIntegrityViolationException ex) {
            // Hai request cùng khóa đến đồng thời: bắt ngoài giao dịch rồi đọc lại đơn cũ
            if (idempotencyKey != null && !idempotencyKey.isBlank()) {
                var replayed = posOrderService.findReplayedOrder(idempotencyKey);
                if (replayed.isPresent()) {
                    return ResponseEntity.ok()
                            .header(HEADER_IDEMPOTENT_REPLAYED, "true")
                            .body(replayed.get());
                }
            }
            throw ex;
        }
    }

    @GetMapping("/{id}/receipt")
    @PreAuthorize("hasAnyRole('CASHIER','MANAGER')")
    public OrderReceiptResponse getReceipt(@PathVariable Long id) {
        return posOrderService.getReceipt(id);
    }
}
