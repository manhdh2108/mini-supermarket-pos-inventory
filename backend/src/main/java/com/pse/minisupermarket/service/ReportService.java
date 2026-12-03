package com.pse.minisupermarket.service;

import com.pse.minisupermarket.dto.report.RevenueReportResponse;
import com.pse.minisupermarket.dto.report.RevenueReportResponse.DailyRevenueDto;
import com.pse.minisupermarket.dto.report.StockMovementReportResponse;
import com.pse.minisupermarket.dto.report.StockMovementReportResponse.StockMovementRowDto;
import com.pse.minisupermarket.exception.BusinessException;
import com.pse.minisupermarket.exception.ErrorCode;
import com.pse.minisupermarket.util.MoneyCalculator;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ báo cáo doanh thu (API 15) và nhập - xuất - tồn (API 16) theo Mục 6.8.
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private static final long MAX_RANGE_DAYS = 93;

    private final EntityManager entityManager;

    // API 15: báo cáo doanh thu theo ngày (chỉ tính đơn COMPLETED), đủ mọi ngày trong khoảng
    @Transactional(readOnly = true)
    public RevenueReportResponse getRevenueReport(String fromStr, String toStr) {
        DateRange range = parseAndValidateDateRange(fromStr, toStr);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createNativeQuery("""
                SELECT o.business_date,
                       COUNT(DISTINCT o.id) AS order_count,
                       COALESCE(SUM(oi.line_net), 0) AS net_revenue,
                       COALESCE(SUM(oi.tax_amount), 0) AS tax_amount,
                       COALESCE(SUM(oi.line_total), 0) AS gross_sales,
                       COALESCE(SUM(oi.cost_amount), 0) AS cost_of_goods
                FROM orders o
                JOIN order_items oi ON oi.order_id = o.id
                WHERE o.status = 'COMPLETED'
                  AND o.business_date >= :fromDate
                  AND o.business_date <= :toDate
                GROUP BY o.business_date
                ORDER BY o.business_date ASC
                """)
                .setParameter("fromDate", range.from())
                .setParameter("toDate", range.to())
                .getResultList();

        Map<LocalDate, DailyAggregation> aggByDate = new HashMap<>();
        long totalOrders = 0;
        BigDecimal totalNet = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;

        for (Object[] r : rows) {
            LocalDate date = toLocalDate(r[0]);
            long orderCount = ((Number) r[1]).longValue();
            BigDecimal net = MoneyCalculator.round0(toBigDecimal(r[2]));
            BigDecimal tax = MoneyCalculator.round0(toBigDecimal(r[3]));
            BigDecimal gross = MoneyCalculator.round0(toBigDecimal(r[4]));
            BigDecimal cost = MoneyCalculator.round0(toBigDecimal(r[5]));

            aggByDate.put(date, new DailyAggregation(orderCount, net, cost));
            totalOrders += orderCount;
            totalNet = totalNet.add(net);
            totalTax = totalTax.add(tax);
            totalGross = totalGross.add(gross);
            totalCost = totalCost.add(cost);
        }

        // Lấp đủ mọi ngày trong khoảng [from, to]; ngày không có đơn có giá trị 0
        List<DailyRevenueDto> days = new ArrayList<>();
        for (LocalDate d = range.from(); !d.isAfter(range.to()); d = d.plusDays(1)) {
            DailyAggregation agg = aggByDate.get(d);
            if (agg == null) {
                days.add(new DailyRevenueDto(d, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
            } else {
                BigDecimal grossProfit = agg.netRevenue().subtract(agg.costOfGoods());
                days.add(new DailyRevenueDto(d, agg.orderCount(), agg.netRevenue(), agg.costOfGoods(), grossProfit));
            }
        }

        BigDecimal totalGrossProfit = totalNet.subtract(totalCost);
        return new RevenueReportResponse(
                range.from(),
                range.to(),
                totalOrders,
                totalNet,
                totalTax,
                totalGross,
                totalCost,
                totalGrossProfit,
                days
        );
    }

    // API 16: báo cáo nhập - xuất - tồn theo khoảng [fromTs, toTs) đọc trực tiếp từ sổ cái
    @Transactional(readOnly = true)
    public StockMovementReportResponse getStockMovementReport(String fromStr, String toStr) {
        DateRange range = parseAndValidateDateRange(fromStr, toStr);
        LocalDateTime fromTs = range.from().atStartOfDay();
        LocalDateTime toTs = range.to().plusDays(1).atStartOfDay();

        @SuppressWarnings("unchecked")
        List<Object[]> rawRows = entityManager.createNativeQuery("""
                SELECT p.id, p.sku, p.name, p.base_unit,
                  SUM(CASE WHEN l.created_at < :fromTs THEN l.qty_change ELSE 0 END) AS opening_qty,
                  SUM(CASE WHEN l.created_at >= :fromTs AND l.voucher_type = 'RECEIPT' THEN l.qty_change ELSE 0 END) AS receipt_qty,
                  -SUM(CASE WHEN l.created_at >= :fromTs AND l.voucher_type = 'SALE' THEN l.qty_change ELSE 0 END) AS sale_qty,
                  SUM(CASE WHEN l.created_at >= :fromTs AND l.voucher_type = 'ADJUSTMENT' AND l.qty_change > 0 THEN l.qty_change ELSE 0 END) AS adjust_in_qty,
                  -SUM(CASE WHEN l.created_at >= :fromTs AND l.voucher_type = 'ADJUSTMENT' AND l.qty_change < 0 THEN l.qty_change ELSE 0 END) AS adjust_out_qty
                FROM inventory_ledgers l
                JOIN import_layers il    ON il.id = l.import_layer_id
                JOIN inventory_batches b ON b.id = il.batch_id
                JOIN products p          ON p.id = b.product_id
                WHERE l.created_at < :toTs
                GROUP BY p.id, p.sku, p.name, p.base_unit
                ORDER BY p.sku
                """)
                .setParameter("fromTs", fromTs)
                .setParameter("toTs", toTs)
                .getResultList();

        List<StockMovementRowDto> rows = new ArrayList<>(rawRows.size());
        for (Object[] r : rawRows) {
            Long productId = ((Number) r[0]).longValue();
            String sku = (String) r[1];
            String name = (String) r[2];
            String baseUnit = (String) r[3];
            BigDecimal opening = normalizeQty(toBigDecimal(r[4]));
            BigDecimal receipt = normalizeQty(toBigDecimal(r[5]));
            BigDecimal sale = normalizeQty(toBigDecimal(r[6]));
            BigDecimal adjustIn = normalizeQty(toBigDecimal(r[7]));
            BigDecimal adjustOut = normalizeQty(toBigDecimal(r[8]));
            BigDecimal closing = normalizeQty(
                    opening.add(receipt).subtract(sale).add(adjustIn).subtract(adjustOut)
            );

            rows.add(new StockMovementRowDto(
                    productId, sku, name, baseUnit,
                    opening, receipt, sale, adjustIn, adjustOut, closing
            ));
        }

        return new StockMovementReportResponse(range.from(), range.to(), rows);
    }

    private DateRange parseAndValidateDateRange(String fromStr, String toStr) {
        if (fromStr == null || toStr == null || fromStr.isBlank() || toStr.isBlank()) {
            throw new BusinessException(ErrorCode.DATE_RANGE_INVALID);
        }
        try {
            LocalDate from = LocalDate.parse(fromStr.trim());
            LocalDate to = LocalDate.parse(toStr.trim());
            if (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
                throw new BusinessException(ErrorCode.DATE_RANGE_INVALID);
            }
            return new DateRange(from, to);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ErrorCode.DATE_RANGE_INVALID);
        }
    }

    private LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate ld) {
            return ld;
        }
        if (value instanceof Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        return LocalDate.parse(value.toString());
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        return new BigDecimal(value.toString());
    }

    private BigDecimal normalizeQty(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return qty.stripTrailingZeros();
    }

    private record DateRange(LocalDate from, LocalDate to) {
    }

    private record DailyAggregation(long orderCount, BigDecimal netRevenue, BigDecimal costOfGoods) {
    }
}
