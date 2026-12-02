package com.pse.minisupermarket.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class MoneyCalculatorTest {

    @Test
    void shouldCalculateTaxInclusiveMilkPack() {
        // Lốc 4 sữa, giá 30000, 8% đã gồm VAT -> lineNet 27778, tax 2222, lineTotal 30000
        MoneyCalculator.LineAmounts result = MoneyCalculator.calculateLine(
                new BigDecimal("30000"),
                BigDecimal.ONE,
                new BigDecimal("8.00"),
                true
        );

        assertThat(result.lineNet()).isEqualByComparingTo("27778");
        assertThat(result.taxAmount()).isEqualByComparingTo("2222");
        assertThat(result.lineTotal()).isEqualByComparingTo("30000");
    }

    @Test
    void shouldCalculateTaxExclusiveWaterBottles() {
        // 3 chai nước, giá 5000, 10% chưa gồm VAT -> lineNet 15000, tax 1500, lineTotal 16500
        MoneyCalculator.LineAmounts result = MoneyCalculator.calculateLine(
                new BigDecimal("5000"),
                new BigDecimal("3"),
                new BigDecimal("10.00"),
                false
        );

        assertThat(result.lineNet()).isEqualByComparingTo("15000");
        assertThat(result.taxAmount()).isEqualByComparingTo("1500");
        assertThat(result.lineTotal()).isEqualByComparingTo("16500");
    }

    @Test
    void shouldReturnZeroTaxWhenTaxRateIsZero() {
        MoneyCalculator.LineAmounts inclusive = MoneyCalculator.calculateLine(
                new BigDecimal("12000"),
                new BigDecimal("2"),
                BigDecimal.ZERO,
                true
        );
        MoneyCalculator.LineAmounts exclusive = MoneyCalculator.calculateLine(
                new BigDecimal("12000"),
                new BigDecimal("2"),
                BigDecimal.ZERO,
                false
        );

        assertThat(inclusive.taxAmount()).isEqualByComparingTo("0");
        assertThat(inclusive.lineNet()).isEqualByComparingTo("24000");
        assertThat(inclusive.lineTotal()).isEqualByComparingTo("24000");

        assertThat(exclusive.taxAmount()).isEqualByComparingTo("0");
        assertThat(exclusive.lineNet()).isEqualByComparingTo("24000");
        assertThat(exclusive.lineTotal()).isEqualByComparingTo("24000");
    }

    @Test
    void shouldCalculateCartE07TotalsAndChange() {
        MoneyCalculator.LineAmounts line1 = MoneyCalculator.calculateLine(
                new BigDecimal("30000"), BigDecimal.ONE, new BigDecimal("8"), true
        );
        MoneyCalculator.LineAmounts line2 = MoneyCalculator.calculateLine(
                new BigDecimal("5000"), new BigDecimal("3"), new BigDecimal("10"), false
        );

        MoneyCalculator.OrderAmounts totals = MoneyCalculator.calculateOrderTotals(List.of(line1, line2));

        assertThat(totals.subtotal()).isEqualByComparingTo("42778");
        assertThat(totals.discountAmount()).isEqualByComparingTo("0");
        assertThat(totals.taxAmount()).isEqualByComparingTo("3722");
        assertThat(totals.totalAmount()).isEqualByComparingTo("46500");
        assertThat(MoneyCalculator.calculateChange(new BigDecimal("50000"), totals.totalAmount()))
                .isEqualByComparingTo("3500");
    }

    @Test
    void shouldCalculatePartCostLineCostAndUnitCostBase() {
        BigDecimal part1 = MoneyCalculator.calculatePartCost(new BigDecimal("5"), new BigDecimal("6000"));
        BigDecimal part2 = MoneyCalculator.calculatePartCost(new BigDecimal("5"), new BigDecimal("6200"));
        BigDecimal lineCost = MoneyCalculator.calculateLineCost(List.of(part1, part2));

        assertThat(lineCost).isEqualByComparingTo("61000.00");
        assertThat(MoneyCalculator.calculateUnitCostBase(new BigDecimal("290000"), new BigDecimal("48")))
                .isEqualByComparingTo("6041.67");
    }
}
