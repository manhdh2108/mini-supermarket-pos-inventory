package com.pse.minisupermarket.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Thuật toán phân bổ tồn kho FEFO/FIFO thuần, không truy cập CSDL (Mục 6.3).
 */
@Component
public class LotAllocator {

    public AllocationResult allocate(List<LayerStock> orderedLayers, BigDecimal requiredBaseQty) {
        List<AllocationPart> parts = new ArrayList<>();
        BigDecimal remaining = requiredBaseQty;

        for (LayerStock layer : orderedLayers) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            if (layer.availableQty().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal take = remaining.min(layer.availableQty());
            parts.add(new AllocationPart(
                    layer.importLayerId(),
                    layer.batchCode(),
                    layer.expiryDate(),
                    take,
                    layer.unitCost()
            ));
            remaining = remaining.subtract(take);
        }

        BigDecimal shortfall = remaining.compareTo(BigDecimal.ZERO) > 0 ? remaining : BigDecimal.ZERO;
        return new AllocationResult(List.copyOf(parts), shortfall);
    }

    /**
     * Trả về danh sách lớp mới sau khi trừ lượng đã phân bổ,
     * dùng khi một giỏ có nhiều dòng cùng sản phẩm.
     */
    public List<LayerStock> deductFromLayers(List<LayerStock> orderedLayers, AllocationResult result) {
        Map<Long, BigDecimal> deductedByLayerId = new HashMap<>();
        for (AllocationPart part : result.parts()) {
            deductedByLayerId.merge(part.importLayerId(), part.takeQty(), BigDecimal::add);
        }

        List<LayerStock> updated = new ArrayList<>(orderedLayers.size());
        for (LayerStock layer : orderedLayers) {
            BigDecimal deducted = deductedByLayerId.getOrDefault(layer.importLayerId(), BigDecimal.ZERO);
            BigDecimal newAvailable = layer.availableQty().subtract(deducted);
            updated.add(new LayerStock(
                    layer.importLayerId(),
                    layer.batchCode(),
                    layer.expiryDate(),
                    newAvailable,
                    layer.unitCost()
            ));
        }
        return updated;
    }

    public record LayerStock(
            Long importLayerId,
            String batchCode,
            LocalDate expiryDate,
            BigDecimal availableQty,
            BigDecimal unitCost
    ) {
    }

    public record AllocationPart(
            Long importLayerId,
            String batchCode,
            LocalDate expiryDate,
            BigDecimal takeQty,
            BigDecimal unitCost
    ) {
    }

    public record AllocationResult(
            List<AllocationPart> parts,
            BigDecimal shortfall
    ) {
        public boolean isFullyAllocated() {
            return shortfall.compareTo(BigDecimal.ZERO) == 0;
        }
    }
}
