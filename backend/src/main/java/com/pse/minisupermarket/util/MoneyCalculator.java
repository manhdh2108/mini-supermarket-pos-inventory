package com.pse.minisupermarket.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Tính tiền, thuế VAT và giá vốn bằng BigDecimal (Mục 6.1, R-01, R-02).
 * Cả quote và complete đều dùng chung các hàm này.
 */
public final class MoneyCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int INTERMEDIATE_SCALE = 10;

    private MoneyCalculator() {
    }

    public static BigDecimal round0(BigDecimal value) {
        return value.setScale(0, RoundingMode.HALF_UP);
    }

    public static LineAmounts calculateLine(
            BigDecimal unitPrice,
            BigDecimal quantity,
            BigDecimal taxRate,
            boolean isTaxInclusive
    ) {
        BigDecimal lineGross = round0(unitPrice.multiply(quantity));
        if (isTaxInclusive) {
            BigDecimal divisor = HUNDRED.add(taxRate);
            BigDecimal rawNet = lineGross.multiply(HUNDRED)
                    .divide(divisor, INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
            BigDecimal lineNet = round0(rawNet);
            BigDecimal taxAmount = lineGross.subtract(lineNet);
            return new LineAmounts(lineNet, taxAmount, lineGross);
        } else {
            BigDecimal lineNet = lineGross;
            BigDecimal rawTax = lineNet.multiply(taxRate)
                    .divide(HUNDRED, INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
            BigDecimal taxAmount = round0(rawTax);
            BigDecimal lineTotal = lineNet.add(taxAmount);
            return new LineAmounts(lineNet, taxAmount, lineTotal);
        }
    }

    public static OrderAmounts calculateOrderTotals(List<LineAmounts> lines) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal taxAmount = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (LineAmounts line : lines) {
            subtotal = subtotal.add(line.lineNet());
            taxAmount = taxAmount.add(line.taxAmount());
            totalAmount = totalAmount.add(line.lineTotal());
        }

        return new OrderAmounts(
                round0(subtotal),
                BigDecimal.ZERO,
                round0(taxAmount),
                round0(totalAmount)
        );
    }

    public static BigDecimal calculateChange(BigDecimal cashReceived, BigDecimal totalAmount) {
        return round0(cashReceived.subtract(totalAmount));
    }

    public static BigDecimal calculatePartCost(BigDecimal deductedQty, BigDecimal unitCost) {
        return deductedQty.multiply(unitCost).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateLineCost(List<BigDecimal> partCosts) {
        BigDecimal total = BigDecimal.ZERO;
        for (BigDecimal cost : partCosts) {
            total = total.add(cost);
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateUnitCostBase(BigDecimal unitCost, BigDecimal conversionFactor) {
        return unitCost.divide(conversionFactor, INTERMEDIATE_SCALE, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public record LineAmounts(BigDecimal lineNet, BigDecimal taxAmount, BigDecimal lineTotal) {
    }

    public record OrderAmounts(
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount
    ) {
    }
}
