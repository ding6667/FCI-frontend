package com.fci.stk.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "t_inventory_log", schema = "fci_stk")
public class TInventoryLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private TBatch batch;

    @NotNull
    @Column(name = "change_type", nullable = false)
    private Byte changeType;

    @NotNull
    @Column(name = "before_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal beforeQty;

    @NotNull
    @Column(name = "change_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal changeQty;

    @NotNull
    @Column(name = "after_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal afterQty;

    @Size(max = 20)
    @Column(name = "ref_type", length = 20)
    private String refType;

    @Size(max = 32)
    @Column(name = "ref_no", length = 32)
    private String refNo;

    @Column(name = "operator_emp_id")
    private Long operatorEmpId;

    @Size(max = 255)
    @Column(name = "remark")
    private String remark;

    @NotNull
    @Column(name = "create_time", nullable = false)
    private Instant createTime;

}