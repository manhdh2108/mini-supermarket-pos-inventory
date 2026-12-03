package com.pse.minisupermarket.service;

import com.pse.minisupermarket.dto.inventory.AdjustmentRequest;
import com.pse.minisupermarket.dto.inventory.AdjustmentResponse;
import com.pse.minisupermarket.dto.inventory.AdjustmentResponse.CreatedByDto;
import com.pse.minisupermarket.entity.ImportLayer;
import com.pse.minisupermarket.entity.InventoryLedger;
import com.pse.minisupermarket.entity.Product;
import com.pse.minisupermarket.entity.User;
import com.pse.minisupermarket.entity.VoucherType;
import com.pse.minisupermarket.exception.BusinessException;
import com.pse.minisupermarket.exception.ErrorCode;
import com.pse.minisupermarket.repository.ImportLayerRepository;
import com.pse.minisupermarket.repository.InventoryLedgerRepository;
import com.pse.minisupermarket.repository.UserRepository;
import com.pse.minisupermarket.util.VoucherCodeGenerator;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ điều chỉnh tồn kho trực tiếp trên lớp nhập (API 11 - chỉ Quản lý, Mục 6.6).
 */
@Service
@RequiredArgsConstructor
public class AdjustmentService {

    private final ImportLayerRepository importLayerRepository;
    private final InventoryLedgerRepository inventoryLedgerRepository;
    private final UserRepository userRepository;
    private final VoucherCodeGenerator voucherCodeGenerator;
    private final AuditLogService auditLogService;
    private final RealtimeEventService realtimeEventService;
    private final EntityManager entityManager;
    private final Clock clock;

    @Transactional(rollbackFor = Exception.class)
    public AdjustmentResponse adjust(AdjustmentRequest request, Long managerId) {
        List<Map<String, String>> validationErrors = new ArrayList<>();
        if (request == null || request.importLayerId() == null) {
            validationErrors.add(Map.of("field", "importLayerId", "reason", "Không được để trống"));
        }
        if (request == null || request.qtyChange() == null) {
            validationErrors.add(Map.of("field", "qtyChange", "reason", "Không được để trống"));
        }

        String trimmedReason = request != null && request.reason() != null ? request.reason().trim() : "";
        if (trimmedReason.length() < 5 || trimmedReason.length() > 255) {
            validationErrors.add(Map.of("field", "reason", "reason", "Lý do phải từ 5 đến 255 ký tự"));
        }
        if (!validationErrors.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, validationErrors);
        }

        BigDecimal qtyChange = request.qtyChange();
        if (qtyChange.compareTo(BigDecimal.ZERO) == 0) {
            throw new BusinessException(ErrorCode.QTY_INVALID);
        }

        // Khóa lớp nhập theo id (timeout 3 giây) - cho phép điều chỉnh cả lớp thuộc lô đã hết hạn
        entityManager.createNativeQuery("SET SESSION innodb_lock_wait_timeout = 3").executeUpdate();
        ImportLayer layer = importLayerRepository.findForUpdateById(request.importLayerId())
                .orElseThrow(() -> new BusinessException(ErrorCode.LAYER_NOT_FOUND));

        Product product = layer.getBatch().getProduct();
        if (product.isDiscrete() && qtyChange.stripTrailingZeros().scale() > 0) {
            throw new BusinessException(ErrorCode.QTY_INVALID);
        }

        BigDecimal qtyBefore = layer.getAvailableQty();
        BigDecimal qtyAfter = qtyBefore.add(qtyChange);
        if (qtyAfter.compareTo(BigDecimal.ZERO) < 0) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("availableQty", normalizeQty(qtyBefore));
            detail.put("qtyChange", normalizeQty(qtyChange));
            throw new BusinessException(ErrorCode.ADJUST_EXCEEDS_STOCK, List.of(detail));
        }

        User manager = userRepository.findById(managerId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_UNAUTHORIZED));

        LocalDateTime now = LocalDateTime.now(clock);
        String voucherCode = voucherCodeGenerator.generateAdjustmentCode();

        layer.setAvailableQty(qtyAfter);
        importLayerRepository.save(layer);

        // Ghi 1 dòng sổ cái ADJUSTMENT có lý do trong cùng giao dịch
        InventoryLedger ledger = new InventoryLedger();
        ledger.setVoucherType(VoucherType.ADJUSTMENT);
        ledger.setVoucherCode(voucherCode);
        ledger.setImportLayer(layer);
        ledger.setQtyChange(qtyChange);
        ledger.setQtyBefore(qtyBefore);
        ledger.setQtyAfter(qtyAfter);
        ledger.setReason(trimmedReason);
        ledger.setCreatedBy(manager);
        ledger.setCreatedAt(now);
        inventoryLedgerRepository.save(ledger);

        auditLogService.record(
                manager,
                "STOCK_ADJUST",
                "IMPORT_LAYER",
                layer.getId(),
                "voucherCode=" + voucherCode + ", qtyChange=" + normalizeQty(qtyChange).toPlainString()
                        + ", reason=" + trimmedReason
        );
        realtimeEventService.publishAfterCommit(
                "STOCK_ADJUSTED",
                List.of(product.getId()),
                "Quản lý vừa điều chỉnh tồn kho " + product.getName() + " (" + product.getSku() + ")"
        );

        return new AdjustmentResponse(
                voucherCode,
                layer.getId(),
                product.getId(),
                product.getSku(),
                layer.getBatch().getBatchCode(),
                normalizeQty(qtyBefore),
                normalizeQty(qtyChange),
                normalizeQty(qtyAfter),
                trimmedReason,
                new CreatedByDto(manager.getId(), manager.getFullName()),
                now.atZone(clock.getZone()).toOffsetDateTime()
        );
    }

    private BigDecimal normalizeQty(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return qty.stripTrailingZeros();
    }
}
