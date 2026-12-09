package com.fci.pur.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "t_purchase_order_item", schema = "fci_pur")
public class TPurchaseOrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "po_id", nullable = false)
    private Long poId;

    @NotNull
    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @Size(max = 10)
    @Column(name = "grade_required", length = 10)
    private String gradeRequired;

    @NotNull
    @Column(name = "purchase_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal purchaseQty;

    @NotNull
    @Column(name = "tax_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal taxPrice;

    @Column(name = "no_tax_price", precision = 10, scale = 2)
    private BigDecimal noTaxPrice;

    @NotNull
    @ColumnDefault("0.00")
    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "arrived_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal arrivedQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "rejected_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal rejectedQty;

    @Column(name = "last_arrive_time")
    private Instant lastArriveTime;

    @NotNull
    @Column(name = "create_time", nullable = false)
    private Instant createTime;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "update_time", nullable = false)
    private Instant updateTime;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "is_deleted", nullable = false)
    private Byte isDeleted;

}