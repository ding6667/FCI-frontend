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
@Table(name = "t_waste_record", schema = "fci_stk")
public class TWasteRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 32)
    @NotNull
    @Column(name = "waste_no", nullable = false, length = 32)
    private String wasteNo;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private TBatch batch;

    @Column(name = "target_sku_id")
    private Long targetSkuId;

    @NotNull
    @Column(name = "waste_type", nullable = false)
    private Byte wasteType;

    @NotNull
    @Column(name = "waste_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal wasteQty;

    @Column(name = "net_weight", precision = 10, scale = 3)
    private BigDecimal netWeight;

    @Column(name = "unit_cost", precision = 10, scale = 2)
    private BigDecimal unitCost;

    @NotNull
    @Column(name = "waste_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal wasteAmount;

    @Size(max = 30)
    @Column(name = "reason_code", length = 30)
    private String reasonCode;

    @Size(max = 255)
    @Column(name = "evidence_url")
    private String evidenceUrl;

    @NotNull
    @Column(name = "approval_id", nullable = false)
    private Long approvalId;

    @NotNull
    @Column(name = "operator_emp_id", nullable = false)
    private Long operatorEmpId;

    @NotNull
    @Column(name = "occur_time", nullable = false)
    private Instant occurTime;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "handle_status", nullable = false)
    private Byte handleStatus;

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