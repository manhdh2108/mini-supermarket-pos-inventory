package com.pse.minisupermarket.service;

import com.pse.minisupermarket.dto.product.CreateProductRequest;
import com.pse.minisupermarket.dto.product.CreateProductRequest.CreateProductUnitRequest;
import com.pse.minisupermarket.dto.product.ProductDetailResponse;
import com.pse.minisupermarket.dto.product.ProductDetailResponse.ProductUnitDetailDto;
import com.pse.minisupermarket.dto.product.ProductListResponse;
import com.pse.minisupermarket.dto.product.ProductListResponse.ProductSummaryDto;
import com.pse.minisupermarket.dto.product.ProductListResponse.ProductSummaryUnitDto;
import com.pse.minisupermarket.dto.product.UpdateProductRequest;
import com.pse.minisupermarket.dto.product.UpdateProductRequest.UpdateProductUnitRequest;
import com.pse.minisupermarket.entity.Product;
import com.pse.minisupermarket.entity.ProductUnit;
import com.pse.minisupermarket.entity.UserRole;
import com.pse.minisupermarket.exception.BusinessException;
import com.pse.minisupermarket.exception.ErrorCode;
import com.pse.minisupermarket.repository.ImportLayerRepository;
import com.pse.minisupermarket.repository.OrderItemRepository;
import com.pse.minisupermarket.repository.ProductRepository;
import com.pse.minisupermarket.repository.ProductUnitRepository;
import com.pse.minisupermarket.security.CurrentUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ quản lý hàng hóa và đơn vị bán (API 4, 5, 6, 7).
 */
@Service
@RequiredArgsConstructor
public class ProductService {

    private static final BigDecimal MAX_TAX_RATE = BigDecimal.valueOf(100);

    private final ProductRepository productRepository;
    private final ProductUnitRepository productUnitRepository;
    private final ImportLayerRepository importLayerRepository;
    private final OrderItemRepository orderItemRepository;
    private final AuditLogService auditLogService;
    private final RealtimeEventService realtimeEventService;
    private final Clock clock;

    // API 4: tìm kiếm hàng hóa có phân trang; includeInactive chỉ có tác dụng với Quản lý
    @Transactional(readOnly = true)
    public ProductListResponse searchProducts(
            String keyword,
            int page,
            int size,
            boolean includeInactive,
            CurrentUser currentUser
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        boolean allowInactive = includeInactive && currentUser.role() == UserRole.MANAGER;
        String trimmedKeyword = keyword != null ? keyword.trim() : null;

        Page<Product> productPage = productRepository.search(
                trimmedKeyword,
                allowInactive,
                PageRequest.of(safePage, safeSize)
        );

        List<Long> productIds = productPage.getContent().stream().map(Product::getId).toList();
        Map<Long, List<ProductUnit>> unitsByProductId = productIds.isEmpty()
                ? Collections.emptyMap()
                : productUnitRepository.findByProductIdInOrderByIdAsc(productIds).stream()
                        .collect(Collectors.groupingBy(u -> u.getProduct().getId()));

        List<ProductSummaryDto> items = productPage.getContent().stream()
                .map(product -> toSummaryDto(product, unitsByProductId.getOrDefault(product.getId(), List.of())))
                .toList();

        return new ProductListResponse(items, safePage, safeSize, productPage.getTotalElements());
    }

    // API 5: xem chi tiết sản phẩm kèm cờ khóa trường hasLayers và hasSales
    @Transactional(readOnly = true)
    public ProductDetailResponse getProductDetail(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
        List<ProductUnit> units = productUnitRepository.findByProductIdOrderByIdAsc(productId);
        return toDetailResponse(product, units);
    }

    // API 6: thêm mới sản phẩm và các đơn vị bán (Quản lý)
    @Transactional(rollbackFor = Exception.class)
    public ProductDetailResponse createProduct(CreateProductRequest request, Long actorId) {
        List<Map<String, String>> errors = new ArrayList<>();
        validateCommonProductFields(
                request.sku(), request.name(), request.baseUnit(),
                request.taxRate(), request.isTaxInclusive(), request.hasExpiry(), request.isDiscrete(),
                request.minStockThreshold(), request.expiryWarnDays(), errors
        );

        boolean isDiscrete = Boolean.TRUE.equals(request.isDiscrete());
        if (request.units() == null || request.units().isEmpty()) {
            errors.add(fieldError("units", "Phải có ít nhất một đơn vị bán"));
        } else {
            validateCreateUnits(request.units(), isDiscrete, errors);
        }

        if (!errors.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, errors);
        }

        String sku = request.sku().trim();
        if (productRepository.existsBySku(sku)) {
            throw new BusinessException(ErrorCode.SKU_DUPLICATE);
        }

        // Kiểm tra trùng mã vạch trong cùng request và trong CSDL
        Set<String> seenBarcodes = new HashSet<>();
        for (CreateProductUnitRequest unitReq : request.units()) {
            String barcode = unitReq.barcode().trim();
            if (!seenBarcodes.add(barcode) || productUnitRepository.existsByBarcode(barcode)) {
                throw new BusinessException(ErrorCode.BARCODE_DUPLICATE);
            }
        }

        LocalDateTime now = LocalDateTime.now(clock);
        Product product = new Product();
        product.setSku(sku);
        product.setName(request.name().trim());
        product.setCategory(trimToNull(request.category()));
        product.setBaseUnit(request.baseUnit().trim());
        product.setTaxRate(request.taxRate());
        product.setTaxInclusive(request.isTaxInclusive());
        product.setHasExpiry(request.hasExpiry());
        product.setDiscrete(request.isDiscrete());
        product.setMinStockThreshold(request.minStockThreshold());
        product.setExpiryWarnDays(request.expiryWarnDays());
        product.setActive(true);
        product.setCreatedAt(now);
        product.setUpdatedAt(now);
        Product savedProduct = productRepository.save(product);

        List<ProductUnit> savedUnits = new ArrayList<>();
        for (CreateProductUnitRequest unitReq : request.units()) {
            ProductUnit unit = new ProductUnit();
            unit.setProduct(savedProduct);
            unit.setUnitName(unitReq.unitName().trim());
            unit.setBarcode(unitReq.barcode().trim());
            unit.setConversionFactor(unitReq.conversionFactor());
            unit.setSalePrice(unitReq.salePrice());
            unit.setBase(unitReq.isBase());
            unit.setActive(true);
            savedUnits.add(productUnitRepository.save(unit));
        }

        auditLogService.recordByActorId(
                actorId,
                "PRODUCT_CREATE",
                "PRODUCT",
                savedProduct.getId(),
                "SKU=" + savedProduct.getSku() + ", name=" + savedProduct.getName()
        );
        return toDetailResponse(savedProduct, savedUnits);
    }

    // API 7: cập nhật sản phẩm, thêm/sửa đơn vị (không xóa đơn vị) và bảo vệ trường bị khóa
    @Transactional(rollbackFor = Exception.class)
    public ProductDetailResponse updateProduct(Long productId, UpdateProductRequest request, Long actorId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));

        List<ProductUnit> existingUnits = productUnitRepository.findByProductIdOrderByIdAsc(productId);
        Map<Long, ProductUnit> existingUnitMap = new HashMap<>();
        for (ProductUnit u : existingUnits) {
            existingUnitMap.put(u.getId(), u);
        }

        List<Map<String, String>> errors = new ArrayList<>();
        validateCommonProductFields(
                request.sku(), request.name(), request.baseUnit(),
                request.taxRate(), request.isTaxInclusive(), request.hasExpiry(), request.isDiscrete(),
                request.minStockThreshold(), request.expiryWarnDays(), errors
        );
        if (request.isActive() == null) {
            errors.add(fieldError("isActive", "Không được để trống"));
        }

        boolean isDiscrete = Boolean.TRUE.equals(request.isDiscrete());
        if (request.units() == null || request.units().isEmpty()) {
            errors.add(fieldError("units", "Phải có ít nhất một đơn vị bán"));
        } else {
            validateUpdateUnits(request.units(), existingUnitMap, isDiscrete, errors);
        }

        if (!errors.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, errors);
        }

        // Kiểm tra các trường bị khóa theo Mục 7.3 API 7
        List<Map<String, String>> lockedFields = checkLockedFields(product, request, existingUnitMap);
        if (!lockedFields.isEmpty()) {
            throw new BusinessException(ErrorCode.FIELD_LOCKED, lockedFields);
        }

        String newSku = request.sku().trim();
        if (productRepository.existsBySkuAndIdNot(newSku, productId)) {
            throw new BusinessException(ErrorCode.SKU_DUPLICATE);
        }

        // Kiểm tra trùng mã vạch giữa các đơn vị trong request và trong CSDL
        Set<String> seenBarcodes = new HashSet<>();
        for (UpdateProductUnitRequest unitReq : request.units()) {
            String barcode = unitReq.barcode().trim();
            if (!seenBarcodes.add(barcode)) {
                throw new BusinessException(ErrorCode.BARCODE_DUPLICATE);
            }
            boolean duplicateInDb = unitReq.unitId() == null
                    ? productUnitRepository.existsByBarcode(barcode)
                    : productUnitRepository.existsByBarcodeAndIdNot(barcode, unitReq.unitId());
            if (duplicateInDb) {
                throw new BusinessException(ErrorCode.BARCODE_DUPLICATE);
            }
        }

        product.setSku(newSku);
        product.setName(request.name().trim());
        product.setCategory(trimToNull(request.category()));
        product.setBaseUnit(request.baseUnit().trim());
        product.setTaxRate(request.taxRate());
        product.setTaxInclusive(request.isTaxInclusive());
        product.setHasExpiry(request.hasExpiry());
        product.setDiscrete(request.isDiscrete());
        product.setMinStockThreshold(request.minStockThreshold());
        product.setExpiryWarnDays(request.expiryWarnDays());
        product.setActive(request.isActive());
        product.setUpdatedAt(LocalDateTime.now(clock));
        Product savedProduct = productRepository.save(product);

        for (UpdateProductUnitRequest unitReq : request.units()) {
            ProductUnit unit;
            if (unitReq.unitId() != null) {
                unit = existingUnitMap.get(unitReq.unitId());
            } else {
                unit = new ProductUnit();
                unit.setProduct(savedProduct);
            }
            unit.setUnitName(unitReq.unitName().trim());
            unit.setBarcode(unitReq.barcode().trim());
            unit.setConversionFactor(unitReq.conversionFactor());
            unit.setSalePrice(unitReq.salePrice());
            unit.setBase(unitReq.isBase());
            unit.setActive(unitReq.isActive() != null ? unitReq.isActive() : true);
            productUnitRepository.save(unit);
        }

        List<ProductUnit> updatedUnits = productUnitRepository.findByProductIdOrderByIdAsc(productId);
        auditLogService.recordByActorId(
                actorId,
                "PRODUCT_UPDATE",
                "PRODUCT",
                savedProduct.getId(),
                "SKU=" + savedProduct.getSku() + ", active=" + savedProduct.isActive()
        );
        realtimeEventService.publishAfterCommit(
                "PRODUCT_UPDATED",
                List.of(savedProduct.getId()),
                "Quản lý vừa cập nhật sản phẩm " + savedProduct.getName() + " (" + savedProduct.getSku() + ")"
        );
        return toDetailResponse(savedProduct, updatedUnits);
    }

    private List<Map<String, String>> checkLockedFields(
            Product existing,
            UpdateProductRequest request,
            Map<Long, ProductUnit> existingUnitMap
    ) {
        List<Map<String, String>> locked = new ArrayList<>();

        boolean hasLayers = importLayerRepository.existsByBatchProductId(existing.getId());
        if (hasLayers) {
            if (!existing.getSku().equals(request.sku().trim())) {
                locked.add(Map.of("field", "sku"));
            }
            if (!existing.getBaseUnit().equals(request.baseUnit().trim())) {
                locked.add(Map.of("field", "baseUnit"));
            }
            if (existing.isHasExpiry() != request.hasExpiry()) {
                locked.add(Map.of("field", "hasExpiry"));
            }
            if (existing.isDiscrete() != request.isDiscrete()) {
                locked.add(Map.of("field", "isDiscrete"));
            }
        }

        List<Long> existingUnitIds = existingUnitMap.keySet().stream().toList();
        Set<Long> unitIdsWithSales = existingUnitIds.isEmpty()
                ? Collections.emptySet()
                : orderItemRepository.findUnitIdsWithSales(existingUnitIds);

        List<UpdateProductUnitRequest> reqUnits = request.units();
        for (int i = 0; i < reqUnits.size(); i++) {
            UpdateProductUnitRequest unitReq = reqUnits.get(i);
            if (unitReq.unitId() != null && unitIdsWithSales.contains(unitReq.unitId())) {
                ProductUnit existingUnit = existingUnitMap.get(unitReq.unitId());
                if (existingUnit != null
                        && existingUnit.getConversionFactor().compareTo(unitReq.conversionFactor()) != 0) {
                    locked.add(Map.of("field", "units[" + i + "].conversionFactor"));
                }
            }
        }

        return locked;
    }

    private void validateCommonProductFields(
            String sku,
            String name,
            String baseUnit,
            BigDecimal taxRate,
            Boolean isTaxInclusive,
            Boolean hasExpiry,
            Boolean isDiscrete,
            BigDecimal minStockThreshold,
            Integer expiryWarnDays,
            List<Map<String, String>> errors
    ) {
        if (isBlank(sku) || sku.trim().length() > 50) {
            errors.add(fieldError("sku", "SKU bắt buộc và tối đa 50 ký tự"));
        }
        if (isBlank(name) || name.trim().length() > 200) {
            errors.add(fieldError("name", "Tên sản phẩm bắt buộc và tối đa 200 ký tự"));
        }
        if (isBlank(baseUnit) || baseUnit.trim().length() > 30) {
            errors.add(fieldError("baseUnit", "Đơn vị cơ sở bắt buộc và tối đa 30 ký tự"));
        }
        if (taxRate == null || taxRate.compareTo(BigDecimal.ZERO) < 0 || taxRate.compareTo(MAX_TAX_RATE) > 0) {
            errors.add(fieldError("taxRate", "Thuế suất phải trong khoảng 0 đến 100"));
        }
        if (isTaxInclusive == null) {
            errors.add(fieldError("isTaxInclusive", "Không được để trống"));
        }
        if (hasExpiry == null) {
            errors.add(fieldError("hasExpiry", "Không được để trống"));
        }
        if (isDiscrete == null) {
            errors.add(fieldError("isDiscrete", "Không được để trống"));
        }
        if (minStockThreshold != null && minStockThreshold.compareTo(BigDecimal.ZERO) < 0) {
            errors.add(fieldError("minStockThreshold", "Ngưỡng tồn tối thiểu không được âm"));
        }
        if (expiryWarnDays != null && expiryWarnDays < 0) {
            errors.add(fieldError("expiryWarnDays", "Số ngày cảnh báo hạn không được âm"));
        }
    }

    private void validateCreateUnits(
            List<CreateProductUnitRequest> units,
            boolean isDiscrete,
            List<Map<String, String>> errors
    ) {
        int baseCount = 0;
        for (int i = 0; i < units.size(); i++) {
            CreateProductUnitRequest u = units.get(i);
            String prefix = "units[" + i + "].";
            validateSingleUnit(prefix, u.unitName(), u.barcode(), u.conversionFactor(), u.salePrice(), u.isBase(), isDiscrete, errors);
            if (Boolean.TRUE.equals(u.isBase())) {
                baseCount++;
            }
        }
        if (baseCount != 1) {
            errors.add(fieldError("units", "Phải có đúng một đơn vị cơ sở (isBase = true)"));
        }
    }

    private void validateUpdateUnits(
            List<UpdateProductUnitRequest> units,
            Map<Long, ProductUnit> existingUnitMap,
            boolean isDiscrete,
            List<Map<String, String>> errors
    ) {
        Set<Long> seenUnitIds = new HashSet<>();
        int baseCountInRequest = 0;

        for (int i = 0; i < units.size(); i++) {
            UpdateProductUnitRequest u = units.get(i);
            String prefix = "units[" + i + "].";
            if (u.unitId() != null) {
                if (!existingUnitMap.containsKey(u.unitId())) {
                    errors.add(fieldError(prefix + "unitId", "Đơn vị bán không thuộc sản phẩm này"));
                } else if (!seenUnitIds.add(u.unitId())) {
                    errors.add(fieldError(prefix + "unitId", "Trùng unitId trong yêu cầu"));
                }
            }
            validateSingleUnit(prefix, u.unitName(), u.barcode(), u.conversionFactor(), u.salePrice(), u.isBase(), isDiscrete, errors);
            if (Boolean.TRUE.equals(u.isBase())) {
                baseCountInRequest++;
            }
        }

        // Tính tổng số đơn vị isBase sau cập nhật (gồm cả đơn vị cũ không gửi lên)
        int untouchedBaseCount = 0;
        for (ProductUnit existing : existingUnitMap.values()) {
            if (!seenUnitIds.contains(existing.getId()) && existing.isBase()) {
                untouchedBaseCount++;
            }
        }
        if (baseCountInRequest + untouchedBaseCount != 1) {
            errors.add(fieldError("units", "Phải có đúng một đơn vị cơ sở (isBase = true)"));
        }
    }

    private void validateSingleUnit(
            String prefix,
            String unitName,
            String barcode,
            BigDecimal conversionFactor,
            BigDecimal salePrice,
            Boolean isBase,
            boolean isDiscrete,
            List<Map<String, String>> errors
    ) {
        if (isBlank(unitName) || unitName.trim().length() > 30) {
            errors.add(fieldError(prefix + "unitName", "Tên đơn vị bắt buộc và tối đa 30 ký tự"));
        }
        if (isBlank(barcode) || barcode.trim().length() > 50) {
            errors.add(fieldError(prefix + "barcode", "Mã vạch bắt buộc và tối đa 50 ký tự"));
        }
        if (conversionFactor == null || conversionFactor.compareTo(BigDecimal.ZERO) <= 0) {
            errors.add(fieldError(prefix + "conversionFactor", "Hệ số quy đổi phải lớn hơn 0"));
        } else {
            if (isDiscrete && conversionFactor.stripTrailingZeros().scale() > 0) {
                errors.add(fieldError(prefix + "conversionFactor", "Hàng đếm rời phải có hệ số quy đổi nguyên"));
            }
            if (Boolean.TRUE.equals(isBase) && conversionFactor.compareTo(BigDecimal.ONE) != 0) {
                errors.add(fieldError(prefix + "conversionFactor", "Đơn vị cơ sở phải có hệ số quy đổi bằng 1"));
            }
        }
        if (salePrice == null || salePrice.compareTo(BigDecimal.ZERO) < 0) {
            errors.add(fieldError(prefix + "salePrice", "Giá bán không được âm"));
        }
        if (isBase == null) {
            errors.add(fieldError(prefix + "isBase", "Không được để trống"));
        }
    }

    private ProductSummaryDto toSummaryDto(Product product, List<ProductUnit> units) {
        List<ProductSummaryUnitDto> unitDtos = units.stream()
                .map(u -> new ProductSummaryUnitDto(
                        u.getId(),
                        u.getUnitName(),
                        u.getBarcode(),
                        normalizeQty(u.getConversionFactor()),
                        roundMoney(u.getSalePrice()),
                        u.isBase(),
                        u.isActive()
                ))
                .toList();
        return new ProductSummaryDto(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getBaseUnit(),
                product.isActive(),
                unitDtos
        );
    }

    private ProductDetailResponse toDetailResponse(Product product, List<ProductUnit> units) {
        boolean hasLayers = importLayerRepository.existsByBatchProductId(product.getId());
        List<Long> unitIds = units.stream().map(ProductUnit::getId).toList();
        Set<Long> unitIdsWithSales = unitIds.isEmpty()
                ? Collections.emptySet()
                : orderItemRepository.findUnitIdsWithSales(unitIds);

        List<ProductUnitDetailDto> unitDtos = units.stream()
                .map(u -> new ProductUnitDetailDto(
                        u.getId(),
                        u.getUnitName(),
                        u.getBarcode(),
                        normalizeQty(u.getConversionFactor()),
                        roundMoney(u.getSalePrice()),
                        u.isBase(),
                        u.isActive(),
                        unitIdsWithSales.contains(u.getId())
                ))
                .toList();

        return new ProductDetailResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getCategory(),
                product.getBaseUnit(),
                product.getTaxRate(),
                product.isTaxInclusive(),
                product.isHasExpiry(),
                product.isDiscrete(),
                normalizeQtyOrNull(product.getMinStockThreshold()),
                product.getExpiryWarnDays(),
                product.isActive(),
                hasLayers,
                toOffsetDateTime(product.getCreatedAt()),
                toOffsetDateTime(product.getUpdatedAt()),
                unitDtos
        );
    }

    private OffsetDateTime toOffsetDateTime(LocalDateTime ldt) {
        return ldt != null ? ldt.atZone(clock.getZone()).toOffsetDateTime() : null;
    }

    private BigDecimal roundMoney(BigDecimal amount) {
        return amount.setScale(0, RoundingMode.HALF_UP);
    }

    private BigDecimal normalizeQty(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return qty.stripTrailingZeros();
    }

    private BigDecimal normalizeQtyOrNull(BigDecimal qty) {
        return qty == null ? null : normalizeQty(qty);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Map<String, String> fieldError(String field, String reason) {
        return Map.of("field", field, "reason", reason);
    }
}
