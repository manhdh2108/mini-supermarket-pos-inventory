package com.pse.minisupermarket.controller;

import com.pse.minisupermarket.dto.inventory.CreateReceiptRequest;
import com.pse.minisupermarket.dto.inventory.InventoryAlertsResponse;
import com.pse.minisupermarket.dto.inventory.ProductStockResponse;
import com.pse.minisupermarket.dto.inventory.ReceiptResponse;
import com.pse.minisupermarket.exception.BusinessException;
import com.pse.minisupermarket.exception.ErrorCode;
import com.pse.minisupermarket.security.CurrentUser;
import com.pse.minisupermarket.service.AlertService;
import com.pse.minisupermarket.service.InventoryQueryService;
import com.pse.minisupermarket.service.ReceiptService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller kho: API 8 (nhập kho), API 9 (tra tồn) và API 10 (cảnh báo).
 */
@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final ReceiptService receiptService;
    private final InventoryQueryService inventoryQueryService;
    private final AlertService alertService;

    @PostMapping("/receipts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('WAREHOUSE','MANAGER')")
    public ReceiptResponse createReceipt(
            @RequestBody CreateReceiptRequest request,
            @AuthenticationPrincipal CurrentUser currentUser
    ) {
        try {
            return receiptService.createReceipt(request, currentUser.id());
        } catch (DataIntegrityViolationException ex) {
            // Hai phiếu đồng thời tạo cùng (product_id, batch_code) vi phạm uq_batches_product_code
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("lineNo", 0);
            detail.put("field", "batchCode");
            detail.put("reason", "BATCH_CONFLICT_RETRY");
            throw new BusinessException(ErrorCode.RECEIPT_INVALID, List.of(detail));
        }
    }

    @GetMapping("/stock")
    @PreAuthorize("hasAnyRole('WAREHOUSE','MANAGER')")
    public List<ProductStockResponse> getStock(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "false") boolean includeEmpty
    ) {
        return inventoryQueryService.getStock(productId, keyword, includeEmpty);
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('WAREHOUSE','MANAGER')")
    public InventoryAlertsResponse getAlerts() {
        return alertService.getAlerts();
    }
}
