package com.pse.minisupermarket.controller;

import com.pse.minisupermarket.dto.report.RevenueReportResponse;
import com.pse.minisupermarket.dto.report.StockMovementReportResponse;
import com.pse.minisupermarket.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller báo cáo: API 15 (doanh thu - Quản lý) và API 16 (nhập - xuất - tồn - Kho & Quản lý).
 */
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/revenue")
    @PreAuthorize("hasRole('MANAGER')")
    public RevenueReportResponse getRevenueReport(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to
    ) {
        return reportService.getRevenueReport(from, to);
    }

    @GetMapping("/stock-movement")
    @PreAuthorize("hasAnyRole('WAREHOUSE','MANAGER')")
    public StockMovementReportResponse getStockMovementReport(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to
    ) {
        return reportService.getStockMovementReport(from, to);
    }
}
