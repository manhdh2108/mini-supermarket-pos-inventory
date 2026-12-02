package com.pse.minisupermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "inventory_ledgers")
@Getter
@Setter
@NoArgsConstructor
public class InventoryLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "voucher_type", nullable = false, columnDefinition = "ENUM('RECEIPT','SALE','RETURN','ADJUSTMENT','DISPOSAL','REVERSAL')")
    private VoucherType voucherType;

    @Column(name = "voucher_code", nullable = false, length = 30)
    private String voucherCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "import_layer_id", nullable = false)
    private ImportLayer importLayer;

    @Column(name = "qty_change", nullable = false, precision = 12, scale = 3)
    private BigDecimal qtyChange;

    @Column(name = "qty_before", nullable = false, precision = 12, scale = 3)
    private BigDecimal qtyBefore;

    @Column(name = "qty_after", nullable = false, precision = 12, scale = 3)
    private BigDecimal qtyAfter;

    @Column(name = "reason", length = 255)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME(3)")
    private LocalDateTime createdAt;
}
