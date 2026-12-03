package com.pse.minisupermarket.service;

import com.pse.minisupermarket.config.AppProperties;
import com.pse.minisupermarket.dto.pos.CartItemRequest;
import com.pse.minisupermarket.dto.pos.CompleteOrderRequest;
import com.pse.minisupermarket.dto.pos.OrderLotDto;
import com.pse.minisupermarket.dto.pos.OrderReceiptResponse;
import com.pse.minisupermarket.dto.pos.OrderResponse;
import com.pse.minisupermarket.dto.pos.OrderResponse.CashierDto;
import com.pse.minisupermarket.dto.pos.OrderResponse.OrderLineDto;
import com.pse.minisupermarket.dto.pos.QuoteOrderRequest;
import com.pse.minisupermarket.dto.pos.QuoteOrderResponse;
import com.pse.minisupermarket.dto.pos.QuoteOrderResponse.QuoteLineDto;
import com.pse.minisupermarket.entity.BatchStatus;
import com.pse.minisupermarket.entity.ImportLayer;
import com.pse.minisupermarket.entity.InventoryLedger;
import com.pse.minisupermarket.entity.Order;
import com.pse.minisupermarket.entity.OrderItem;
import com.pse.minisupermarket.entity.OrderItemLayer;
import com.pse.minisupermarket.entity.OrderStatus;
import com.pse.minisupermarket.entity.PaymentMethod;
import com.pse.minisupermarket.entity.Product;
import com.pse.minisupermarket.entity.ProductUnit;
import com.pse.minisupermarket.entity.User;
import com.pse.minisupermarket.entity.VoucherType;
import com.pse.minisupermarket.exception.BusinessException;
import com.pse.minisupermarket.exception.ErrorCode;
import com.pse.minisupermarket.repository.ImportLayerRepository;
import com.pse.minisupermarket.repository.InventoryLedgerRepository;
import com.pse.minisupermarket.repository.OrderItemLayerRepository;
import com.pse.minisupermarket.repository.OrderItemRepository;
import com.pse.minisupermarket.repository.OrderRepository;
import com.pse.minisupermarket.repository.ProductUnitRepository;
import com.pse.minisupermarket.repository.UserRepository;
import com.pse.minisupermarket.service.LotAllocator.AllocationPart;
import com.pse.minisupermarket.service.LotAllocator.AllocationResult;
import com.pse.minisupermarket.service.LotAllocator.LayerStock;
import com.pse.minisupermarket.util.MoneyCalculator;
import com.pse.minisupermarket.util.MoneyCalculator.LineAmounts;
import com.pse.minisupermarket.util.MoneyCalculator.OrderAmounts;
import com.pse.minisupermarket.util.VoucherCodeGenerator;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ bán hàng POS: tạm tính (API 12), chốt đơn tiền mặt có khóa & Idempotency-Key (API 13), xem hóa đơn (API 14).
 */
@Service
@RequiredArgsConstructor
public class PosOrderService {

    private final ProductUnitRepository productUnitRepository;
    private final ImportLayerRepository importLayerRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderItemLayerRepository orderItemLayerRepository;
    private final InventoryLedgerRepository inventoryLedgerRepository;
    private final UserRepository userRepository;
    private final InventoryQueryService inventoryQueryService;
    private final LotAllocator lotAllocator;
    private final VoucherCodeGenerator voucherCodeGenerator;
    private final AppProperties appProperties;
    private final AuditLogService auditLogService;
    private final EntityManager entityManager;
    private final Clock clock;

    // API 12: tạm tính tiền hàng, VAT và lô đề nghị (không khóa dòng, không ghi dữ liệu)
    @Transactional(readOnly = true)
    public QuoteOrderResponse quote(QuoteOrderRequest request) {
        List<ResolvedCartLine> lines = resolveAndValidateCart(request != null ? request.items() : null);
        LocalDate businessDate = LocalDate.now(clock);

        // Nạp danh sách lớp hợp lệ trong bộ nhớ để các dòng cùng sản phẩm trừ nối tiếp
        Map<Long, List<LayerStock>> remainingLayersByProduct = new HashMap<>();
        for (ResolvedCartLine line : lines) {
            Product product = line.product();
            remainingLayersByProduct.computeIfAbsent(
                    product.getId(),
                    id -> inventoryQueryService.findSellableLayers(product, businessDate)
            );
        }

        List<LineAmounts> lineAmountsList = new ArrayList<>();
        List<QuoteLineDto> quoteLines = new ArrayList<>();

        for (ResolvedCartLine line : lines) {
            LineAmounts amounts = MoneyCalculator.calculateLine(
                    line.unit().getSalePrice(),
                    line.quantity(),
                    line.product().getTaxRate(),
                    line.product().isTaxInclusive()
            );
            lineAmountsList.add(amounts);

            List<LayerStock> availableLayers = remainingLayersByProduct.get(line.product().getId());
            AllocationResult allocation = lotAllocator.allocate(availableLayers, line.baseQuantity());
            remainingLayersByProduct.put(
                    line.product().getId(),
                    lotAllocator.deductFromLayers(availableLayers, allocation)
            );

            List<OrderLotDto> lotDtos = allocation.parts().stream()
                    .map(p -> new OrderLotDto(p.importLayerId(), p.batchCode(), p.expiryDate(), normalizeQty(p.takeQty())))
                    .toList();

            quoteLines.add(new QuoteLineDto(
                    line.lineNo(),
                    line.product().getId(),
                    line.product().getSku(),
                    line.product().getName(),
                    line.unit().getId(),
                    line.unit().getUnitName(),
                    normalizeQty(line.quantity()),
                    normalizeQty(line.baseQuantity()),
                    MoneyCalculator.round0(line.unit().getSalePrice()),
                    line.product().getTaxRate(),
                    line.product().isTaxInclusive(),
                    amounts.lineNet(),
                    amounts.taxAmount(),
                    amounts.lineTotal(),
                    allocation.isFullyAllocated(),
                    lotDtos
            ));
        }

        OrderAmounts totals = MoneyCalculator.calculateOrderTotals(lineAmountsList);
        return new QuoteOrderResponse(
                PaymentMethod.CASH.name(),
                quoteLines,
                totals.subtotal(),
                totals.discountAmount(),
                totals.taxAmount(),
                totals.totalAmount()
        );
    }

    // API 13: chốt đơn tiền mặt trong 1 giao dịch, khóa lớp theo productId tăng dần (Mục 6.4)
    @Transactional(rollbackFor = Exception.class)
    public CompletionResult complete(String idempotencyKey, CompleteOrderRequest request, Long cashierId) {
        String validKey = validateIdempotencyKey(idempotencyKey);
        String incomingHash = computeRequestHash(request);

        // Bước 1: kiểm tra nếu khóa đã tồn tại -> so requestHash, khác nội dung trả 409, giống thì trả hóa đơn cũ (HTTP 200 + Idempotent-Replayed)
        Optional<Order> existingOrder = orderRepository.findByIdempotencyKey(validKey);
        if (existingOrder.isPresent()) {
            Order existing = existingOrder.get();
            if (existing.getRequestHash() != null && !existing.getRequestHash().equals(incomingHash)) {
                throw new BusinessException(ErrorCode.IDEMPOTENCY_KEY_REUSED);
            }
            return new CompletionResult(buildOrderResponse(existing), true);
        }

        // Bước 2 & 3: kiểm tra đầu vào giỏ hàng, đơn vị bán và số lượng quy đổi
        List<ResolvedCartLine> lines = resolveAndValidateCart(request != null ? request.items() : null);

        if (request.paymentMethod() == null || !PaymentMethod.CASH.name().equals(request.paymentMethod())) {
            throw new BusinessException(ErrorCode.PAYMENT_METHOD_UNSUPPORTED);
        }

        // Bước 4: tính tiền bằng cùng hàm MoneyCalculator với quote
        List<LineAmounts> lineAmountsList = new ArrayList<>();
        for (ResolvedCartLine line : lines) {
            lineAmountsList.add(MoneyCalculator.calculateLine(
                    line.unit().getSalePrice(),
                    line.quantity(),
                    line.product().getTaxRate(),
                    line.product().isTaxInclusive()
            ));
        }
        OrderAmounts totals = MoneyCalculator.calculateOrderTotals(lineAmountsList);

        if (request.expectedTotal() == null || request.expectedTotal().compareTo(totals.totalAmount()) != 0) {
            throw new BusinessException(
                    ErrorCode.PRICE_CHANGED,
                    List.of(Map.of("newTotal", totals.totalAmount()))
            );
        }
        if (request.cashReceived() == null || request.cashReceived().compareTo(totals.totalAmount()) < 0) {
            throw new BusinessException(ErrorCode.CASH_NOT_ENOUGH);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate businessDate = now.toLocalDate();

        // Bước 5: sắp productId tăng dần và khóa lớp nhập (timeout 3 giây) để tránh deadlock
        entityManager.createNativeQuery("SET SESSION innodb_lock_wait_timeout = 3").executeUpdate();

        TreeMap<Long, Product> sortedProducts = new TreeMap<>();
        for (ResolvedCartLine line : lines) {
            sortedProducts.putIfAbsent(line.product().getId(), line.product());
        }

        Map<Long, ImportLayer> lockedLayerEntityById = new HashMap<>();
        Map<Long, List<LayerStock>> remainingLayersByProduct = new HashMap<>();

        for (Map.Entry<Long, Product> entry : sortedProducts.entrySet()) {
            Long productId = entry.getKey();
            Product product = entry.getValue();
            List<ImportLayer> lockedLayers = product.isHasExpiry()
                    ? importLayerRepository.lockFefo(productId, BatchStatus.ACTIVE, businessDate)
                    : importLayerRepository.lockFifo(productId, BatchStatus.ACTIVE, businessDate);

            List<LayerStock> stockList = new ArrayList<>(lockedLayers.size());
            for (ImportLayer layer : lockedLayers) {
                lockedLayerEntityById.put(layer.getId(), layer);
                stockList.add(new LayerStock(
                        layer.getId(),
                        layer.getBatch().getBatchCode(),
                        layer.getBatch().getExpiryDate(),
                        layer.getAvailableQty(),
                        layer.getUnitCost()
                ));
            }
            remainingLayersByProduct.put(productId, stockList);
        }

        // Bước 6: phân bổ từng dòng và gom tất cả dòng thiếu tồn vào một lỗi INSUFFICIENT_STOCK
        List<AllocationResult> lineAllocations = new ArrayList<>(lines.size());
        List<Map<String, Object>> insufficientDetails = new ArrayList<>();

        for (ResolvedCartLine line : lines) {
            List<LayerStock> availableLayers = remainingLayersByProduct.get(line.product().getId());
            BigDecimal availableBaseQty = availableLayers.stream()
                    .map(LayerStock::availableQty)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            AllocationResult allocation = lotAllocator.allocate(availableLayers, line.baseQuantity());
            lineAllocations.add(allocation);

            if (!allocation.isFullyAllocated()) {
                Map<String, Object> detail = new LinkedHashMap<>();
                detail.put("unitId", line.unit().getId());
                detail.put("requestedBaseQty", normalizeQty(line.baseQuantity()));
                detail.put("availableBaseQty", normalizeQty(availableBaseQty));
                insufficientDetails.add(detail);
            } else {
                remainingLayersByProduct.put(
                        line.product().getId(),
                        lotAllocator.deductFromLayers(availableLayers, allocation)
                );
            }
        }

        if (!insufficientDetails.isEmpty()) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK, insufficientDetails);
        }

        // Bước 7: INSERT orders -> flush -> gán order_code
        User cashier = userRepository.findById(cashierId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_UNAUTHORIZED));
        BigDecimal cashReceived = MoneyCalculator.round0(request.cashReceived());
        BigDecimal changeAmount = MoneyCalculator.calculateChange(cashReceived, totals.totalAmount());

        Order order = new Order();
        order.setIdempotencyKey(validKey);
        order.setRequestHash(incomingHash);
        order.setCashier(cashier);
        order.setBusinessDate(businessDate);
        order.setSubtotal(totals.subtotal());
        order.setDiscountAmount(totals.discountAmount());
        order.setTaxAmount(totals.taxAmount());
        order.setTotalAmount(totals.totalAmount());
        order.setPaymentMethod(PaymentMethod.CASH);
        order.setCashReceived(cashReceived);
        order.setChangeAmount(changeAmount);
        order.setStatus(OrderStatus.COMPLETED);
        order.setCreatedAt(now);

        order = orderRepository.saveAndFlush(order);
        String orderCode = voucherCodeGenerator.generateOrderCode(businessDate, order.getId());
        order.setOrderCode(orderCode);
        order = orderRepository.save(order);

        // Bước 8: ghi order_items, order_item_layers, trừ available_qty và ghi sổ cái SALE
        List<OrderLineDto> orderLineDtos = new ArrayList<>(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            ResolvedCartLine line = lines.get(i);
            LineAmounts amounts = lineAmountsList.get(i);
            AllocationResult allocation = lineAllocations.get(i);

            List<BigDecimal> partCosts = allocation.parts().stream()
                    .map(p -> MoneyCalculator.calculatePartCost(p.takeQty(), p.unitCost()))
                    .toList();
            BigDecimal lineCost = MoneyCalculator.calculateLineCost(partCosts);

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setLineNo(line.lineNo());
            orderItem.setProduct(line.product());
            orderItem.setUnit(line.unit());
            orderItem.setQuantity(line.quantity());
            orderItem.setBaseQuantity(line.baseQuantity());
            orderItem.setUnitPrice(line.unit().getSalePrice());
            orderItem.setTaxRate(line.product().getTaxRate());
            orderItem.setTaxInclusive(line.product().isTaxInclusive());
            orderItem.setLineNet(amounts.lineNet());
            orderItem.setTaxAmount(amounts.taxAmount());
            orderItem.setLineTotal(amounts.lineTotal());
            orderItem.setCostAmount(lineCost);
            OrderItem savedItem = orderItemRepository.save(orderItem);

            List<OrderLotDto> lotDtos = new ArrayList<>(allocation.parts().size());
            for (AllocationPart part : allocation.parts()) {
                ImportLayer layer = lockedLayerEntityById.get(part.importLayerId());

                OrderItemLayer oil = new OrderItemLayer();
                oil.setOrderItem(savedItem);
                oil.setImportLayer(layer);
                oil.setDeductedQty(part.takeQty());
                oil.setUnitCost(part.unitCost());
                orderItemLayerRepository.save(oil);

                BigDecimal qtyBefore = layer.getAvailableQty();
                BigDecimal qtyAfter = qtyBefore.subtract(part.takeQty());
                layer.setAvailableQty(qtyAfter);
                importLayerRepository.save(layer);

                InventoryLedger ledger = new InventoryLedger();
                ledger.setVoucherType(VoucherType.SALE);
                ledger.setVoucherCode(orderCode);
                ledger.setImportLayer(layer);
                ledger.setQtyChange(part.takeQty().negate());
                ledger.setQtyBefore(qtyBefore);
                ledger.setQtyAfter(qtyAfter);
                ledger.setReason(null);
                ledger.setCreatedBy(cashier);
                ledger.setCreatedAt(now);
                inventoryLedgerRepository.save(ledger);

                lotDtos.add(new OrderLotDto(
                        part.importLayerId(),
                        part.batchCode(),
                        part.expiryDate(),
                        normalizeQty(part.takeQty())
                ));
            }

            orderLineDtos.add(new OrderLineDto(
                    line.lineNo(),
                    line.product().getId(),
                    line.product().getSku(),
                    line.product().getName(),
                    line.unit().getId(),
                    line.unit().getUnitName(),
                    normalizeQty(line.quantity()),
                    normalizeQty(line.baseQuantity()),
                    MoneyCalculator.round0(line.unit().getSalePrice()),
                    line.product().getTaxRate(),
                    line.product().isTaxInclusive(),
                    amounts.lineNet(),
                    amounts.taxAmount(),
                    amounts.lineTotal(),
                    lotDtos
            ));
        }

        auditLogService.record(
                cashier,
                "ORDER_COMPLETE",
                "ORDER",
                order.getId(),
                "orderCode=" + orderCode + ", total=" + order.getTotalAmount().toPlainString()
        );

        OrderResponse response = new OrderResponse(
                order.getId(),
                order.getOrderCode(),
                order.getBusinessDate(),
                order.getCreatedAt().atZone(clock.getZone()).toOffsetDateTime(),
                new CashierDto(cashier.getId(), cashier.getFullName()),
                order.getPaymentMethod().name(),
                orderLineDtos,
                order.getSubtotal(),
                order.getDiscountAmount(),
                order.getTaxAmount(),
                order.getTotalAmount(),
                order.getCashReceived(),
                order.getChangeAmount()
        );
        return new CompletionResult(response, false);
    }

    // Đọc lại hóa đơn khi xảy ra xung đột đồng thời cùng Idempotency-Key (gọi ngoài giao dịch chốt đơn)
    @Transactional(readOnly = true)
    public Optional<OrderResponse> findReplayedOrder(String idempotencyKey) {
        return orderRepository.findByIdempotencyKey(idempotencyKey.trim())
                .map(this::buildOrderResponse);
    }

    // API 14: xem hóa đơn theo id, bổ sung storeName và printedAt
    @Transactional(readOnly = true)
    public OrderReceiptResponse getReceipt(Long orderId) {
        Order order = orderRepository.findWithCashierById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        OrderResponse orderResponse = buildOrderResponse(order);
        return OrderReceiptResponse.from(
                orderResponse,
                appProperties.getStore().getName(),
                OffsetDateTime.now(clock)
        );
    }

    private OrderResponse buildOrderResponse(Order order) {
        List<OrderItem> items = orderItemRepository.findByOrderIdOrderByLineNoAsc(order.getId());
        List<Long> itemIds = items.stream().map(OrderItem::getId).toList();
        Map<Long, List<OrderItemLayer>> layersByItemId = itemIds.isEmpty()
                ? Map.of()
                : orderItemLayerRepository.findByOrderItemIdInOrderByIdAsc(itemIds).stream()
                        .collect(Collectors.groupingBy(oil -> oil.getOrderItem().getId()));

        List<OrderLineDto> lineDtos = items.stream()
                .map(item -> {
                    List<OrderLotDto> lots = layersByItemId.getOrDefault(item.getId(), List.of()).stream()
                            .map(oil -> new OrderLotDto(
                                    oil.getImportLayer().getId(),
                                    oil.getImportLayer().getBatch().getBatchCode(),
                                    oil.getImportLayer().getBatch().getExpiryDate(),
                                    normalizeQty(oil.getDeductedQty())
                            ))
                            .toList();
                    return new OrderLineDto(
                            item.getLineNo(),
                            item.getProduct().getId(),
                            item.getProduct().getSku(),
                            item.getProduct().getName(),
                            item.getUnit().getId(),
                            item.getUnit().getUnitName(),
                            normalizeQty(item.getQuantity()),
                            normalizeQty(item.getBaseQuantity()),
                            MoneyCalculator.round0(item.getUnitPrice()),
                            item.getTaxRate(),
                            item.isTaxInclusive(),
                            MoneyCalculator.round0(item.getLineNet()),
                            MoneyCalculator.round0(item.getTaxAmount()),
                            MoneyCalculator.round0(item.getLineTotal()),
                            lots
                    );
                })
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderCode(),
                order.getBusinessDate(),
                order.getCreatedAt().atZone(clock.getZone()).toOffsetDateTime(),
                new CashierDto(order.getCashier().getId(), order.getCashier().getFullName()),
                order.getPaymentMethod().name(),
                lineDtos,
                MoneyCalculator.round0(order.getSubtotal()),
                MoneyCalculator.round0(order.getDiscountAmount()),
                MoneyCalculator.round0(order.getTaxAmount()),
                MoneyCalculator.round0(order.getTotalAmount()),
                order.getCashReceived() != null ? MoneyCalculator.round0(order.getCashReceived()) : null,
                order.getChangeAmount() != null ? MoneyCalculator.round0(order.getChangeAmount()) : null
        );
    }

    private List<ResolvedCartLine> resolveAndValidateCart(List<CartItemRequest> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException(ErrorCode.CART_EMPTY);
        }

        Set<Long> seenUnitIds = new HashSet<>();
        List<ResolvedCartLine> resolved = new ArrayList<>(items.size());

        for (int i = 0; i < items.size(); i++) {
            CartItemRequest req = items.get(i);
            if (req.unitId() == null) {
                throw new BusinessException(ErrorCode.UNIT_NOT_FOUND);
            }
            if (!seenUnitIds.add(req.unitId())) {
                throw new BusinessException(ErrorCode.DUPLICATE_LINE);
            }
            if (req.quantity() == null || req.quantity().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException(ErrorCode.QTY_INVALID);
            }

            ProductUnit unit = productUnitRepository.findWithProductById(req.unitId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.UNIT_NOT_FOUND));
            Product product = unit.getProduct();
            if (!unit.isActive() || !product.isActive()) {
                throw new BusinessException(ErrorCode.PRODUCT_INACTIVE);
            }

            BigDecimal baseQty = req.quantity().multiply(unit.getConversionFactor());
            if (product.isDiscrete() && baseQty.stripTrailingZeros().scale() > 0) {
                throw new BusinessException(ErrorCode.QTY_INVALID);
            }

            resolved.add(new ResolvedCartLine(i + 1, product, unit, req.quantity(), baseQty));
        }

        return resolved;
    }

    private String validateIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.trim().isEmpty()) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_KEY_MISSING);
        }
        String trimmed = idempotencyKey.trim();
        try {
            UUID.fromString(trimmed);
            return trimmed;
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_KEY_MISSING);
        }
    }

    // Băm SHA-256 nội dung yêu cầu đã chuẩn hóa để so khớp khi gửi lại cùng Idempotency-Key
    private String computeRequestHash(CompleteOrderRequest request) {
        String method = request != null && request.paymentMethod() != null ? request.paymentMethod().trim() : "";
        String cash = request != null && request.cashReceived() != null
                ? normalizeQty(request.cashReceived()).toPlainString() : "";
        String expected = request != null && request.expectedTotal() != null
                ? normalizeQty(request.expectedTotal()).toPlainString() : "";
        String itemsPart = "";
        if (request != null && request.items() != null) {
            itemsPart = request.items().stream()
                    .sorted(Comparator.comparing(
                            CartItemRequest::unitId,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(item -> (item.unitId() != null ? item.unitId().toString() : "null")
                            + ":" + (item.quantity() != null ? normalizeQty(item.quantity()).toPlainString() : "null"))
                    .collect(Collectors.joining(","));
        }
        String canonical = method + "|" + cash + "|" + expected + "|" + itemsPart;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 không khả dụng", ex);
        }
    }

    private BigDecimal normalizeQty(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return qty.stripTrailingZeros();
    }

    private record ResolvedCartLine(
            int lineNo,
            Product product,
            ProductUnit unit,
            BigDecimal quantity,
            BigDecimal baseQuantity
    ) {
    }

    public record CompletionResult(OrderResponse response, boolean replayed) {
    }
}
