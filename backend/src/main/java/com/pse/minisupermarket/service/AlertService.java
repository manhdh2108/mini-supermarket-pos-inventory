package com.pse.minisupermarket.service;

import com.pse.minisupermarket.config.AppProperties;
import com.pse.minisupermarket.dto.inventory.InventoryAlertsResponse;
import com.pse.minisupermarket.dto.inventory.InventoryAlertsResponse.ExpiredAlertDto;
import com.pse.minisupermarket.dto.inventory.InventoryAlertsResponse.LowStockAlertDto;
import com.pse.minisupermarket.dto.inventory.InventoryAlertsResponse.NearExpiryAlertDto;
import com.pse.minisupermarket.dto.inventory.InventoryAlertsResponse.ThresholdNotSetAlertDto;
import com.pse.minisupermarket.entity.ImportLayer;
import com.pse.minisupermarket.entity.InventoryBatch;
import com.pse.minisupermarket.entity.Product;
import com.pse.minisupermarket.repository.ImportLayerRepository;
import com.pse.minisupermarket.repository.ProductRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ tính cảnh báo kho trực tiếp theo Mục 6.7 (API 10).
 * Chỉ xét sản phẩm đang bán (is_active = TRUE).
 */
@Service
@RequiredArgsConstructor
public class AlertService {

    private final ProductRepository productRepository;
    private final ImportLayerRepository importLayerRepository;
    private final InventoryQueryService inventoryQueryService;
    private final AppProperties appProperties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public InventoryAlertsResponse getAlerts() {
        LocalDate businessDate = LocalDate.now(clock);
        List<Product> activeProducts = productRepository.findByIsActiveTrueOrderByIdAsc();

        List<LowStockAlertDto> lowStock = new ArrayList<>();
        List<ThresholdNotSetAlertDto> thresholdNotSet = new ArrayList<>();

        for (Product product : activeProducts) {
            if (product.getMinStockThreshold() == null) {
                thresholdNotSet.add(new ThresholdNotSetAlertDto(
                        product.getId(),
                        product.getSku(),
                        product.getName()
                ));
            } else {
                BigDecimal sellableQty = inventoryQueryService.calculateSellableQty(product.getId(), businessDate);
                if (sellableQty.compareTo(product.getMinStockThreshold()) <= 0) {
                    lowStock.add(new LowStockAlertDto(
                            product.getId(),
                            product.getSku(),
                            product.getName(),
                            sellableQty,
                            normalizeQty(product.getMinStockThreshold())
                    ));
                }
            }
        }

        // Gom tổng tồn còn lại theo từng lô của các sản phẩm đang bán
        List<Long> activeProductIds = activeProducts.stream().map(Product::getId).toList();
        List<ImportLayer> allLayers = activeProductIds.isEmpty()
                ? List.of()
                : importLayerRepository.findAllWithBatchByProductIds(activeProductIds);

        Map<Long, InventoryBatch> batchById = new LinkedHashMap<>();
        Map<Long, BigDecimal> qtyByBatchId = new LinkedHashMap<>();
        for (ImportLayer layer : allLayers) {
            InventoryBatch batch = layer.getBatch();
            batchById.putIfAbsent(batch.getId(), batch);
            qtyByBatchId.merge(batch.getId(), layer.getAvailableQty(), BigDecimal::add);
        }

        int defaultWarnDays = appProperties.getStore().getDefaultExpiryWarnDays();
        List<NearExpiryAlertDto> nearExpiry = new ArrayList<>();
        List<ExpiredAlertDto> expired = new ArrayList<>();

        for (Map.Entry<Long, BigDecimal> entry : qtyByBatchId.entrySet()) {
            BigDecimal batchQty = entry.getValue();
            if (batchQty.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            InventoryBatch batch = batchById.get(entry.getKey());
            if (batch.getExpiryDate() == null) {
                continue;
            }
            Product product = batch.getProduct();
            long daysToExpiry = ChronoUnit.DAYS.between(businessDate, batch.getExpiryDate());
            if (daysToExpiry < 0) {
                expired.add(new ExpiredAlertDto(
                        product.getId(),
                        product.getSku(),
                        batch.getId(),
                        batch.getBatchCode(),
                        batch.getExpiryDate(),
                        daysToExpiry,
                        normalizeQty(batchQty)
                ));
            } else {
                int warnDays = product.getExpiryWarnDays() != null
                        ? product.getExpiryWarnDays()
                        : defaultWarnDays;
                if (daysToExpiry <= warnDays) {
                    nearExpiry.add(new NearExpiryAlertDto(
                            product.getId(),
                            product.getSku(),
                            batch.getId(),
                            batch.getBatchCode(),
                            batch.getExpiryDate(),
                            daysToExpiry,
                            normalizeQty(batchQty),
                            warnDays
                    ));
                }
            }
        }

        // Sắp xếp theo Mục 6.7: lowStock theo sellableQty tăng dần; lô theo daysToExpiry tăng dần
        lowStock.sort(Comparator.comparing(LowStockAlertDto::sellableQty)
                .thenComparing(LowStockAlertDto::productId));
        nearExpiry.sort(Comparator.comparingLong(NearExpiryAlertDto::daysToExpiry)
                .thenComparing(NearExpiryAlertDto::batchId));
        expired.sort(Comparator.comparingLong(ExpiredAlertDto::daysToExpiry)
                .thenComparing(ExpiredAlertDto::batchId));

        return new InventoryAlertsResponse(businessDate, lowStock, nearExpiry, expired, thresholdNotSet);
    }

    private BigDecimal normalizeQty(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return qty.stripTrailingZeros();
    }
}
