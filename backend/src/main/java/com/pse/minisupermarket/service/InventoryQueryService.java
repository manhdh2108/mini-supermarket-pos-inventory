package com.pse.minisupermarket.service;

import com.pse.minisupermarket.config.AppProperties;
import com.pse.minisupermarket.dto.inventory.ProductStockResponse;
import com.pse.minisupermarket.dto.inventory.ProductStockResponse.BatchStockDto;
import com.pse.minisupermarket.dto.inventory.ProductStockResponse.LayerStockDto;
import com.pse.minisupermarket.dto.product.ProductLookupResponse;
import com.pse.minisupermarket.dto.product.ProductLookupResponse.LookupUnitDto;
import com.pse.minisupermarket.dto.product.ProductLookupResponse.SuggestedLotDto;
import com.pse.minisupermarket.entity.BatchStatus;
import com.pse.minisupermarket.entity.ImportLayer;
import com.pse.minisupermarket.entity.InventoryBatch;
import com.pse.minisupermarket.entity.Product;
import com.pse.minisupermarket.entity.ProductUnit;
import com.pse.minisupermarket.exception.BusinessException;
import com.pse.minisupermarket.exception.ErrorCode;
import com.pse.minisupermarket.repository.ImportLayerRepository;
import com.pse.minisupermarket.repository.ProductRepository;
import com.pse.minisupermarket.repository.ProductUnitRepository;
import com.pse.minisupermarket.service.LotAllocator.AllocationPart;
import com.pse.minisupermarket.service.LotAllocator.AllocationResult;
import com.pse.minisupermarket.service.LotAllocator.LayerStock;
import com.pse.minisupermarket.util.MoneyCalculator;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ tra cứu tồn kho không khóa dòng (ATP, tồn vật lý, tra mã vạch POS).
 */
@Service
@RequiredArgsConstructor
public class InventoryQueryService {

    private final ImportLayerRepository importLayerRepository;
    private final ProductRepository productRepository;
    private final ProductUnitRepository productUnitRepository;
    private final LotAllocator lotAllocator;
    private final AppProperties appProperties;
    private final Clock clock;

    // Hàm duy nhất tính số còn bán được (ATP) theo Mục 1.4 & 6.2
    @Transactional(readOnly = true)
    public BigDecimal calculateSellableQty(Long productId, LocalDate businessDate) {
        return normalizeQty(importLayerRepository.sumSellableQty(productId, BatchStatus.ACTIVE, businessDate));
    }

    // Tổng tồn vật lý (gồm cả lô hết hạn) theo Mục 6.2
    @Transactional(readOnly = true)
    public BigDecimal calculatePhysicalQty(Long productId) {
        return normalizeQty(importLayerRepository.sumPhysicalQty(productId));
    }

    // Lấy danh sách lớp hợp lệ để bán theo thứ tự FEFO (có HSD) hoặc FIFO (không HSD)
    @Transactional(readOnly = true)
    public List<LayerStock> findSellableLayers(Product product, LocalDate businessDate) {
        List<ImportLayer> layers = product.isHasExpiry()
                ? importLayerRepository.findSellableFefo(product.getId(), BatchStatus.ACTIVE, businessDate)
                : importLayerRepository.findSellableFifo(product.getId(), BatchStatus.ACTIVE, businessDate);

        return layers.stream()
                .map(layer -> new LayerStock(
                        layer.getId(),
                        layer.getBatch().getBatchCode(),
                        layer.getBatch().getExpiryDate(),
                        layer.getAvailableQty(),
                        layer.getUnitCost()
                ))
                .toList();
    }

    // API 3: tra mã vạch, trả thông tin sản phẩm, tồn bán được và lô đề nghị (không khóa dòng)
    @Transactional(readOnly = true)
    public ProductLookupResponse lookupByBarcode(String barcode, BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.QTY_INVALID);
        }

        ProductUnit unit = productUnitRepository.findWithProductByBarcode(barcode.trim())
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));

        Product product = unit.getProduct();
        if (!unit.isActive() || !product.isActive()) {
            throw new BusinessException(ErrorCode.PRODUCT_INACTIVE);
        }

        BigDecimal baseQuantity = quantity.multiply(unit.getConversionFactor());
        if (product.isDiscrete() && hasFractionalPart(baseQuantity)) {
            throw new BusinessException(ErrorCode.QTY_INVALID);
        }

        LocalDate businessDate = LocalDate.now(clock);
        BigDecimal sellableQty = calculateSellableQty(product.getId(), businessDate);
        List<LayerStock> orderedLayers = findSellableLayers(product, businessDate);
        AllocationResult allocation = lotAllocator.allocate(orderedLayers, baseQuantity);

        int warnDays = product.getExpiryWarnDays() != null
                ? product.getExpiryWarnDays()
                : appProperties.getStore().getDefaultExpiryWarnDays();

        List<SuggestedLotDto> suggestedLots = allocation.parts().stream()
                .map(part -> toSuggestedLot(part, businessDate, warnDays))
                .toList();

        LookupUnitDto unitDto = new LookupUnitDto(
                unit.getId(),
                unit.getUnitName(),
                unit.getBarcode(),
                normalizeQty(unit.getConversionFactor()),
                MoneyCalculator.round0(unit.getSalePrice())
        );

        return new ProductLookupResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getBaseUnit(),
                product.isHasExpiry(),
                product.isDiscrete(),
                product.getTaxRate(),
                product.isTaxInclusive(),
                unitDto,
                sellableQty,
                suggestedLots,
                allocation.isFullyAllocated()
        );
    }

    // API 9: tra tồn kho theo sản phẩm, lô và lớp nhập (xếp theo FEFO/FIFO, không khóa dòng)
    @Transactional(readOnly = true)
    public List<ProductStockResponse> getStock(Long productId, String keyword, boolean includeEmpty) {
        LocalDate businessDate = LocalDate.now(clock);
        String trimmedKeyword = keyword != null ? keyword.trim() : null;
        List<Product> products = productRepository.findForStockView(productId, trimmedKeyword);
        if (products.isEmpty()) {
            return List.of();
        }

        List<Long> productIds = products.stream().map(Product::getId).toList();
        Map<Long, List<ImportLayer>> layersByProductId = importLayerRepository
                .findAllWithBatchByProductIds(productIds).stream()
                .collect(Collectors.groupingBy(l -> l.getBatch().getProduct().getId()));

        List<ProductStockResponse> responses = new ArrayList<>();
        for (Product product : products) {
            List<ImportLayer> productLayers = layersByProductId.getOrDefault(product.getId(), List.of());
            BigDecimal physicalQty = calculatePhysicalQty(product.getId());
            BigDecimal sellableQty = calculateSellableQty(product.getId(), businessDate);

            // Gom lớp theo lô, lọc lớp hết tồn nếu includeEmpty = false
            Map<Long, List<ImportLayer>> layersByBatchId = new LinkedHashMap<>();
            Map<Long, InventoryBatch> batchById = new LinkedHashMap<>();
            for (ImportLayer layer : productLayers) {
                if (!includeEmpty && layer.getAvailableQty().compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                InventoryBatch batch = layer.getBatch();
                batchById.putIfAbsent(batch.getId(), batch);
                layersByBatchId.computeIfAbsent(batch.getId(), k -> new ArrayList<>()).add(layer);
            }

            List<BatchEntry> batchEntries = new ArrayList<>();
            for (Map.Entry<Long, List<ImportLayer>> entry : layersByBatchId.entrySet()) {
                InventoryBatch batch = batchById.get(entry.getKey());
                List<ImportLayer> batchLayers = entry.getValue();
                batchLayers.sort(Comparator.comparing(ImportLayer::getReceivedAt).thenComparing(ImportLayer::getId));
                LocalDateTime earliestReceivedAt = batchLayers.get(0).getReceivedAt();
                batchEntries.add(new BatchEntry(batch, batchLayers, earliestReceivedAt));
            }

            // Sắp lô theo FEFO (có HSD) hoặc FIFO (không HSD)
            if (product.isHasExpiry()) {
                batchEntries.sort(Comparator
                        .comparing((BatchEntry be) -> be.batch().getExpiryDate(), Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(BatchEntry::earliestReceivedAt)
                        .thenComparing(be -> be.batch().getId()));
            } else {
                batchEntries.sort(Comparator
                        .comparing(BatchEntry::earliestReceivedAt)
                        .thenComparing(be -> be.batch().getId()));
            }

            List<BatchStockDto> batchDtos = batchEntries.stream()
                    .map(be -> toBatchStockDto(be.batch(), be.layers(), businessDate))
                    .toList();

            responses.add(new ProductStockResponse(
                    product.getId(),
                    product.getSku(),
                    product.getName(),
                    product.getBaseUnit(),
                    product.isDiscrete(),
                    physicalQty,
                    sellableQty,
                    product.getMinStockThreshold() == null ? null : normalizeQty(product.getMinStockThreshold()),
                    batchDtos
            ));
        }

        return responses;
    }

    private BatchStockDto toBatchStockDto(InventoryBatch batch, List<ImportLayer> layers, LocalDate businessDate) {
        Long daysToExpiry = batch.getExpiryDate() == null
                ? null
                : ChronoUnit.DAYS.between(businessDate, batch.getExpiryDate());
        boolean sellable = batch.getStatus() == BatchStatus.ACTIVE
                && (batch.getExpiryDate() == null || !batch.getExpiryDate().isBefore(businessDate));

        List<LayerStockDto> layerDtos = layers.stream()
                .map(layer -> new LayerStockDto(
                        layer.getId(),
                        layer.getReceiptCode(),
                        layer.getReceivedAt().atZone(clock.getZone()).toOffsetDateTime(),
                        normalizeQty(layer.getUnitCost()),
                        normalizeQty(layer.getInitialQty()),
                        normalizeQty(layer.getAvailableQty())
                ))
                .toList();

        return new BatchStockDto(
                batch.getId(),
                batch.getBatchCode(),
                batch.getExpiryDate(),
                batch.getStatus().name(),
                daysToExpiry,
                sellable,
                layerDtos
        );
    }

    private record BatchEntry(InventoryBatch batch, List<ImportLayer> layers, LocalDateTime earliestReceivedAt) {
    }

    private SuggestedLotDto toSuggestedLot(AllocationPart part, LocalDate businessDate, int warnDays) {
        boolean isNearExpiry = false;
        if (part.expiryDate() != null) {
            long daysToExpiry = ChronoUnit.DAYS.between(businessDate, part.expiryDate());
            isNearExpiry = daysToExpiry >= 0 && daysToExpiry <= warnDays;
        }
        return new SuggestedLotDto(
                part.importLayerId(),
                part.batchCode(),
                part.expiryDate(),
                isNearExpiry,
                normalizeQty(part.takeQty())
        );
    }

    private boolean hasFractionalPart(BigDecimal value) {
        return value.stripTrailingZeros().scale() > 0;
    }

    private BigDecimal normalizeQty(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return qty.stripTrailingZeros();
    }
}
