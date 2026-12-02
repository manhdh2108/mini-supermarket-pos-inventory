package com.pse.minisupermarket.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.pse.minisupermarket.service.LotAllocator.AllocationResult;
import com.pse.minisupermarket.service.LotAllocator.LayerStock;
import com.pse.minisupermarket.util.MoneyCalculator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class LotAllocatorTest {

    private final LotAllocator allocator = new LotAllocator();

    @Test
    void fefoSameExpiryTakesEarlierImportLayerFirst() {
        LocalDate sameExpiry = LocalDate.of(2026, 12, 4);
        List<LayerStock> layers = List.of(
                new LayerStock(3L, "L-CANHAN", sameExpiry, new BigDecimal("12"), new BigDecimal("6200")),
                new LayerStock(4L, "L-CANHAN", sameExpiry, new BigDecimal("8"), new BigDecimal("6250"))
        );

        AllocationResult result = allocator.allocate(layers, new BigDecimal("15"));

        assertThat(result.isFullyAllocated()).isTrue();
        assertThat(result.parts()).hasSize(2);
        assertThat(result.parts().get(0).importLayerId()).isEqualTo(3L);
        assertThat(result.parts().get(0).takeQty()).isEqualByComparingTo("12");
        assertThat(result.parts().get(1).importLayerId()).isEqualTo(4L);
        assertThat(result.parts().get(1).takeQty()).isEqualByComparingTo("3");
    }

    @Test
    void fifoTakesOldestLayerWithoutTouchingNextLayer_E04() {
        List<LayerStock> layers = List.of(
                new LayerStock(7L, "PN-SEED-01", null, new BigDecimal("30"), new BigDecimal("3500")),
                new LayerStock(8L, "PN-SEED-02", null, new BigDecimal("24"), new BigDecimal("3800"))
        );

        AllocationResult result = allocator.allocate(layers, new BigDecimal("30"));

        assertThat(result.isFullyAllocated()).isTrue();
        assertThat(result.parts()).hasSize(1);
        assertThat(result.parts().get(0).importLayerId()).isEqualTo(7L);
        assertThat(result.parts().get(0).takeQty()).isEqualByComparingTo("30");
    }

    @Test
    void allocatesAcrossMultipleLayers_E03() {
        LocalDate d = LocalDate.of(2026, 12, 1);
        List<LayerStock> layers = List.of(
                new LayerStock(2L, "L-HOMNAY", d, new BigDecimal("5"), new BigDecimal("6000")),
                new LayerStock(3L, "L-CANHAN", d.plusDays(3), new BigDecimal("12"), new BigDecimal("6200"))
        );

        AllocationResult result = allocator.allocate(layers, new BigDecimal("10"));

        assertThat(result.isFullyAllocated()).isTrue();
        assertThat(result.parts()).hasSize(2);
        assertThat(result.parts().get(0).importLayerId()).isEqualTo(2L);
        assertThat(result.parts().get(0).takeQty()).isEqualByComparingTo("5");
        assertThat(result.parts().get(1).importLayerId()).isEqualTo(3L);
        assertThat(result.parts().get(1).takeQty()).isEqualByComparingTo("5");

        BigDecimal totalCost = MoneyCalculator.calculateLineCost(
                result.parts().stream()
                        .map(p -> MoneyCalculator.calculatePartCost(p.takeQty(), p.unitCost()))
                        .toList()
        );
        assertThat(totalCost).isEqualByComparingTo("61000.00");
    }

    @Test
    void returnsShortfallWhenInsufficientStock() {
        LocalDate d = LocalDate.of(2026, 12, 1);
        List<LayerStock> layers = List.of(
                new LayerStock(2L, "L-HOMNAY", d, new BigDecimal("5"), new BigDecimal("6000")),
                new LayerStock(3L, "L-CANHAN", d.plusDays(3), new BigDecimal("12"), new BigDecimal("6200"))
        );

        AllocationResult result = allocator.allocate(layers, new BigDecimal("20"));

        assertThat(result.isFullyAllocated()).isFalse();
        assertThat(result.shortfall()).isEqualByComparingTo("3");
        assertThat(result.parts()).hasSize(2);
    }

    @Test
    void twoLinesSameProductShareRemainingInMemoryLayers() {
        LocalDate d = LocalDate.of(2026, 12, 1);
        List<LayerStock> initialLayers = List.of(
                new LayerStock(2L, "L-HOMNAY", d, new BigDecimal("5"), new BigDecimal("6000")),
                new LayerStock(3L, "L-CANHAN", d.plusDays(3), new BigDecimal("12"), new BigDecimal("6200"))
        );

        // Line 1: 1 lốc 4 = 4 hộp -> takes 4 from layer 2 (1 remaining in layer 2)
        AllocationResult line1 = allocator.allocate(initialLayers, new BigDecimal("4"));
        List<LayerStock> remainingAfterLine1 = allocator.deductFromLayers(initialLayers, line1);

        // Line 2: 3 hộp -> takes remaining 1 from layer 2, then 2 from layer 3
        AllocationResult line2 = allocator.allocate(remainingAfterLine1, new BigDecimal("3"));

        assertThat(line1.isFullyAllocated()).isTrue();
        assertThat(line1.parts()).hasSize(1);
        assertThat(line1.parts().get(0).importLayerId()).isEqualTo(2L);
        assertThat(line1.parts().get(0).takeQty()).isEqualByComparingTo("4");

        assertThat(line2.isFullyAllocated()).isTrue();
        assertThat(line2.parts()).hasSize(2);
        assertThat(line2.parts().get(0).importLayerId()).isEqualTo(2L);
        assertThat(line2.parts().get(0).takeQty()).isEqualByComparingTo("1");
        assertThat(line2.parts().get(1).importLayerId()).isEqualTo(3L);
        assertThat(line2.parts().get(1).takeQty()).isEqualByComparingTo("2");
    }
}
