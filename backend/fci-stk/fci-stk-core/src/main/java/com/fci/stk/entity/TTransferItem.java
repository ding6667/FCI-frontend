package com.fci.stk.entity;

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
@Table(name = "t_transfer_item", schema = "fci_stk")
public class TTransferItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transfer_id", nullable = false)
    private TTransferOrder transferOrder;

    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private TBatch batch;

    @NotNull
    @Column(name = "apply_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal applyQty;

    @ColumnDefault("0.000")
    @Column(name = "out_qty", precision = 10, scale = 3)
    private BigDecimal outQty;

    @ColumnDefault("0.000")
    @Column(name = "in_qty", precision = 10, scale = 3)
    private BigDecimal inQty;

    @ColumnDefault("0.000")
    @Column(name = "diff_qty", precision = 10, scale = 3)
    private BigDecimal diffQty;

    @Column(name = "cost_price", precision = 10, scale = 2)
    private BigDecimal costPrice;

    @Size(max = 255)
    @Column(name = "diff_reason")
    private String diffReason;

    @Column(name = "handle_type")
    private Byte handleType;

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