package com.pse.minisupermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "import_layers")
@Getter
@Setter
@NoArgsConstructor
public class ImportLayer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private InventoryBatch batch;

    @Column(name = "receipt_code", nullable = false, length = 30)
    private String receiptCode;

    @Column(name = "supplier_name", length = 150)
    private String supplierName;

    @Column(name = "received_at", nullable = false, columnDefinition = "DATETIME(3)")
    private LocalDateTime receivedAt;

    @Column(name = "unit_cost", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "initial_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal initialQty;

    @Column(name = "available_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal availableQty;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME(3)")
    private LocalDateTime createdAt;
}
