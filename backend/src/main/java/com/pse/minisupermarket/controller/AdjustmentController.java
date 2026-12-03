package com.pse.minisupermarket.controller;

import com.pse.minisupermarket.dto.inventory.AdjustmentRequest;
import com.pse.minisupermarket.dto.inventory.AdjustmentResponse;
import com.pse.minisupermarket.security.CurrentUser;
import com.pse.minisupermarket.service.AdjustmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller cho API 11: Quản lý điều chỉnh tồn kho trực tiếp có lý do.
 */
@RestController
@RequestMapping("/api/v1/inventory/adjustments")
@RequiredArgsConstructor
public class AdjustmentController {

    private final AdjustmentService adjustmentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MANAGER')")
    public AdjustmentResponse adjust(
            @RequestBody AdjustmentRequest request,
            @AuthenticationPrincipal CurrentUser currentUser
    ) {
        return adjustmentService.adjust(request, currentUser.id());
    }
}
