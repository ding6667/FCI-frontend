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
@Table(name = "t_inventory_lock", schema = "fci_stk")
public class TInventoryLock {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 32)
    @NotNull
    @Column(name = "lock_no", nullable = false, length = 32)
    private String lockNo;

    @NotNull
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Size(max = 22)
    @NotNull
    @Column(name = "order_no", nullable = false, length = 22)
    private String orderNo;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private TBatch batch;

    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @NotNull
    @Column(name = "lock_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal lockQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "released_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal releasedQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "deducted_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal deductedQty;

    @NotNull
    @Column(name = "lock_time", nullable = false)
    private Instant lockTime;

    @NotNull
    @Column(name = "release_time", nullable = false)
    private Instant releaseTime;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "status", nullable = false)
    private Byte status;

    @Size(max = 50)
    @Column(name = "release_reason", length = 50)
    private String releaseReason;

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