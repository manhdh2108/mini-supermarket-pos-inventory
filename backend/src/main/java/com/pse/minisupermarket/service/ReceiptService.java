package com.pse.minisupermarket.service;

import com.pse.minisupermarket.config.AppProperties;
import com.pse.minisupermarket.dto.inventory.CreateReceiptRequest;
import com.pse.minisupermarket.dto.inventory.CreateReceiptRequest.ReceiptLineRequest;
import com.pse.minisupermarket.dto.inventory.ReceiptResponse;
import com.pse.minisupermarket.dto.inventory.ReceiptResponse.ReceiptLineResponse;
import com.pse.minisupermarket.dto.inventory.ReceiptResponse.ReceiptWarningDto;
import com.pse.minisupermarket.entity.BatchStatus;
import com.pse.minisupermarket.entity.ImportLayer;
import com.pse.minisupermarket.entity.InventoryBatch;
import com.pse.minisupermarket.entity.InventoryLedger;
import com.pse.minisupermarket.entity.Product;
import com.pse.minisupermarket.entity.ProductUnit;
import com.pse.minisupermarket.entity.User;
import com.pse.minisupermarket.entity.VoucherType;
import com.pse.minisupermarket.exception.BusinessException;
import com.pse.minisupermarket.exception.ErrorCode;
import com.pse.minisupermarket.repository.ImportLayerRepository;
import com.pse.minisupermarket.repository.InventoryBatchRepository;
import com.pse.minisupermarket.repository.InventoryLedgerRepository;
import com.pse.minisupermarket.repository.ProductRepository;
import com.pse.minisupermarket.repository.ProductUnitRepository;
import com.pse.minisupermarket.repository.UserRepository;
import com.pse.minisupermarket.util.MoneyCalculator;
import com.pse.minisupermarket.util.VoucherCodeGenerator;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ nhập kho theo lô, tạo lớp nhập và ghi sổ cái RECEIPT trong cùng giao dịch (Mục 6.5).
 */
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private final ProductRepository productRepository;
    private final ProductUnitRepository productUnitRepository;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final ImportLayerRepository importLayerRepository;
    private final InventoryLedgerRepository inventoryLedgerRepository;
    private final UserRepository userRepository;
    private final VoucherCodeGenerator voucherCodeGenerator;
    private final AppProperties appProperties;
    private final AuditLogService auditLogService;
    private final RealtimeEventService realtimeEventService;
    private final Clock clock;

    @Transactional(rollbackFor = Exception.class)
    public ReceiptResponse createReceipt(CreateReceiptRequest request, Long userId) {
        if (request == null || request.lines() == null || request.lines().isEmpty()) {
            throw new BusinessException(
                    ErrorCode.RECEIPT_INVALID,
                    List.of(lineError(0, "lines", "LINES_EMPTY"))
            );
        }

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate businessDate = now.toLocalDate();
        LocalDateTime receivedAt = request.receivedAt() != null
                ? request.receivedAt().atZoneSameInstant(clock.getZone()).toLocalDateTime()
                : now;

        List<Map<String, Object>> errors = new ArrayList<>();
        List<ValidatedLine> validatedLines = new ArrayList<>();
        // Lưu tạm các lô đã kiểm tra trong cùng phiếu để phát hiện lệch HSD giữa 2 dòng cùng lô
        Map<BatchKey, LocalDate> batchExpiryInReceipt = new HashMap<>();
        Map<BatchKey, InventoryBatch> lockedExistingBatches = new HashMap<>();

        List<ReceiptLineRequest> lines = request.lines();
        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            ReceiptLineRequest line = lines.get(i);
            int errorCountBefore = errors.size();

            Product product = line.productId() != null
                    ? productRepository.findById(line.productId()).orElse(null)
                    : null;
            if (product == null) {
                errors.add(lineError(lineNo, "productId", "PRODUCT_NOT_FOUND"));
                continue;
            }

            ProductUnit unit = line.unitId() != null
                    ? productUnitRepository.findById(line.unitId()).orElse(null)
                    : null;
            if (unit == null || !unit.getProduct().getId().equals(product.getId())) {
                errors.add(lineError(lineNo, "unitId", "UNIT_NOT_OF_PRODUCT"));
            }

            BigDecimal baseQuantity = null;
            if (line.quantity() == null || line.quantity().compareTo(BigDecimal.ZERO) <= 0) {
                errors.add(lineError(lineNo, "quantity", "QTY_NOT_POSITIVE"));
            } else if (unit != null) {
                baseQuantity = line.quantity().multiply(unit.getConversionFactor());
                if (product.isDiscrete() && baseQuantity.stripTrailingZeros().scale() > 0) {
                    errors.add(lineError(lineNo, "quantity", "QTY_FRACTIONAL"));
                }
            }

            if (line.unitCost() == null || line.unitCost().compareTo(BigDecimal.ZERO) < 0) {
                errors.add(lineError(lineNo, "unitCost", "COST_NEGATIVE"));
            }

            String batchCode = null;
            LocalDate mfgDate = null;
            LocalDate expiryDate = null;

            if (product.isHasExpiry()) {
                if (line.batchCode() == null || line.batchCode().trim().isEmpty()) {
                    errors.add(lineError(lineNo, "batchCode", "BATCH_REQUIRED"));
                } else {
                    batchCode = line.batchCode().trim();
                }

                if (line.expiryDate() == null) {
                    errors.add(lineError(lineNo, "expiryDate", "EXPIRY_REQUIRED"));
                } else {
                    expiryDate = line.expiryDate();
                    if (expiryDate.isBefore(businessDate)) {
                        errors.add(lineError(lineNo, "expiryDate", "EXPIRY_PASSED"));
                    }
                    if (line.mfgDate() != null && line.mfgDate().isAfter(expiryDate)) {
                        errors.add(lineError(lineNo, "mfgDate", "MFG_AFTER_EXPIRY"));
                    }
                }
                mfgDate = line.mfgDate();

                // Nếu lô đã tồn tại (trong CSDL hoặc dòng trước cùng phiếu) thì HSD phải khớp tuyệt đối
                if (batchCode != null && expiryDate != null) {
                    BatchKey key = new BatchKey(product.getId(), batchCode);
                    if (batchExpiryInReceipt.containsKey(key)) {
                        if (!Objects.equals(batchExpiryInReceipt.get(key), expiryDate)) {
                            errors.add(lineError(lineNo, "expiryDate", "BATCH_EXPIRY_MISMATCH"));
                        }
                    } else {
                        InventoryBatch existingBatch = inventoryBatchRepository
                                .findForUpdateByProductIdAndBatchCode(product.getId(), batchCode)
                                .orElse(null);
                        if (existingBatch != null) {
                            if (!Objects.equals(existingBatch.getExpiryDate(), expiryDate)) {
                                errors.add(lineError(lineNo, "expiryDate", "BATCH_EXPIRY_MISMATCH"));
                            } else {
                                lockedExistingBatches.put(key, existingBatch);
                                batchExpiryInReceipt.put(key, expiryDate);
                            }
                        } else {
                            batchExpiryInReceipt.put(key, expiryDate);
                        }
                    }
                }
            }

            if (errors.size() == errorCountBefore && unit != null && baseQuantity != null) {
                BigDecimal unitCostBase = MoneyCalculator.calculateUnitCostBase(
                        line.unitCost(), unit.getConversionFactor()
                );
                validatedLines.add(new ValidatedLine(
                        lineNo, product, baseQuantity, unitCostBase, batchCode, mfgDate, expiryDate
                ));
            }
        }

        if (!errors.isEmpty()) {
            throw new BusinessException(ErrorCode.RECEIPT_INVALID, errors);
        }

        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_UNAUTHORIZED));

        String receiptCode = voucherCodeGenerator.generateReceiptCode();
        String supplierName = trimToNull(request.supplierName());

        Map<BatchKey, InventoryBatch> resolvedBatches = new HashMap<>(lockedExistingBatches);
        Map<Long, InventoryBatch> nonExpiryBatchesByProduct = new HashMap<>();

        List<ReceiptLineResponse> lineResponses = new ArrayList<>();
        List<ReceiptWarningDto> warnings = new ArrayList<>();

        for (ValidatedLine line : validatedLines) {
            InventoryBatch batch;
            if (line.product().isHasExpiry()) {
                BatchKey key = new BatchKey(line.product().getId(), line.batchCode());
                batch = resolvedBatches.get(key);
                if (batch == null) {
                    batch = new InventoryBatch();
                    batch.setProduct(line.product());
                    batch.setBatchCode(line.batchCode());
                    batch.setMfgDate(line.mfgDate());
                    batch.setExpiryDate(line.expiryDate());
                    batch.setStatus(BatchStatus.ACTIVE);
                    batch.setCreatedAt(now);
                    batch = inventoryBatchRepository.saveAndFlush(batch);
                    resolvedBatches.put(key, batch);
                }
            } else {
                // Hàng không HSD: dùng chung lô có batch_code = receiptCode cho các dòng cùng sản phẩm
                batch = nonExpiryBatchesByProduct.get(line.product().getId());
                if (batch == null) {
                    batch = new InventoryBatch();
                    batch.setProduct(line.product());
                    batch.setBatchCode(receiptCode);
                    batch.setMfgDate(null);
                    batch.setExpiryDate(null);
                    batch.setStatus(BatchStatus.ACTIVE);
                    batch.setCreatedAt(now);
                    batch = inventoryBatchRepository.saveAndFlush(batch);
                    nonExpiryBatchesByProduct.put(line.product().getId(), batch);
                }
            }

            ImportLayer layer = new ImportLayer();
            layer.setBatch(batch);
            layer.setReceiptCode(receiptCode);
            layer.setSupplierName(supplierName);
            layer.setReceivedAt(receivedAt);
            layer.setUnitCost(line.unitCostBase());
            layer.setInitialQty(line.baseQuantity());
            layer.setAvailableQty(line.baseQuantity());
            layer.setCreatedBy(creator);
            layer.setCreatedAt(now);
            ImportLayer savedLayer = importLayerRepository.save(layer);

            // Ghi 1 dòng sổ cái RECEIPT trong cùng giao dịch (append-only)
            InventoryLedger ledger = new InventoryLedger();
            ledger.setVoucherType(VoucherType.RECEIPT);
            ledger.setVoucherCode(receiptCode);
            ledger.setImportLayer(savedLayer);
            ledger.setQtyChange(line.baseQuantity());
            ledger.setQtyBefore(BigDecimal.ZERO);
            ledger.setQtyAfter(line.baseQuantity());
            ledger.setReason(null);
            ledger.setCreatedBy(creator);
            ledger.setCreatedAt(now);
            inventoryLedgerRepository.save(ledger);

            // Kiểm tra cảnh báo cận hạn (vẫn cho nhập)
            if (line.product().isHasExpiry() && line.expiryDate() != null) {
                int warnDays = line.product().getExpiryWarnDays() != null
                        ? line.product().getExpiryWarnDays()
                        : appProperties.getStore().getDefaultExpiryWarnDays();
                long daysToExpiry = ChronoUnit.DAYS.between(businessDate, line.expiryDate());
                if (daysToExpiry >= 0 && daysToExpiry <= warnDays) {
                    warnings.add(new ReceiptWarningDto(line.lineNo(), "NEAR_EXPIRY"));
                }
            }

            lineResponses.add(new ReceiptLineResponse(
                    line.lineNo(),
                    line.product().getId(),
                    batch.getId(),
                    batch.getBatchCode(),
                    batch.getExpiryDate(),
                    savedLayer.getId(),
                    normalizeQty(line.baseQuantity()),
                    line.unitCostBase()
            ));
        }

        Long firstLayerId = lineResponses.isEmpty() ? null : lineResponses.get(0).importLayerId();
        auditLogService.record(
                creator,
                "RECEIPT_CREATE",
                "RECEIPT",
                firstLayerId,
                "receiptCode=" + receiptCode + ", lines=" + lineResponses.size()
        );
        List<Long> affectedProductIds = lineResponses.stream()
                .map(ReceiptLineResponse::productId)
                .distinct()
                .toList();
        realtimeEventService.publishAfterCommit(
                "STOCK_RECEIVED",
                affectedProductIds,
                "Kho vừa nhập thêm hàng (phiếu " + receiptCode + ")"
        );

        OffsetDateTime receivedAtOffset = receivedAt.atZone(clock.getZone()).toOffsetDateTime();
        return new ReceiptResponse(receiptCode, receivedAtOffset, lineResponses, warnings);
    }

    private Map<String, Object> lineError(int lineNo, String field, String reason) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("lineNo", lineNo);
        map.put("field", field);
        map.put("reason", reason);
        return map;
    }

    private BigDecimal normalizeQty(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return qty.stripTrailingZeros();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record BatchKey(Long productId, String batchCode) {
    }

    private record ValidatedLine(
            int lineNo,
            Product product,
            BigDecimal baseQuantity,
            BigDecimal unitCostBase,
            String batchCode,
            LocalDate mfgDate,
            LocalDate expiryDate
    ) {
    }
}
