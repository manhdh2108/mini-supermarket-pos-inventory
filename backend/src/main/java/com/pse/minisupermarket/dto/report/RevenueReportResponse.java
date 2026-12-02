package com.pse.minisupermarket.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// DTO phản hồi báo cáo doanh thu theo ngày (API 15)
public record RevenueReportResponse(
        LocalDate from,
        LocalDate to,
        long orderCount,
        BigDecimal netRevenue,
        BigDecimal taxAmount,
        BigDecimal grossSales,
        BigDecimal costOfGoods,
        BigDecimal grossProfit,
        List<DailyRevenueDto> days
) {
    public record DailyRevenueDto(
            LocalDate date,
            long orderCount,
            BigDecimal netRevenue,
            BigDecimal costOfGoods,
            BigDecimal grossProfit
    ) {
    }
}
