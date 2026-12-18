package com.fci.stk.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "t_transfer_order", schema = "fci_stk")
public class TTransferOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 32)
    @NotNull
    @Column(name = "transfer_no", nullable = false, length = 32)
    private String transferNo;

    @NotNull
    @Column(name = "from_store_id", nullable = false)
    private Long fromStoreId;

    @NotNull
    @Column(name = "to_store_id", nullable = false)
    private Long toStoreId;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "transfer_type", nullable = false)
    private Byte transferType;

    @Size(max = 255)
    @Column(name = "apply_reason")
    private String applyReason;

    @NotNull
    @Column(name = "apply_emp_id", nullable = false)
    private Long applyEmpId;

    @Column(name = "approval_id")
    private Long approvalId;

    @ColumnDefault("0.000")
    @Column(name = "total_apply_qty", precision = 10, scale = 3)
    private BigDecimal totalApplyQty;

    @ColumnDefault("0.000")
    @Column(name = "total_out_qty", precision = 10, scale = 3)
    private BigDecimal totalOutQty;

    @ColumnDefault("0.000")
    @Column(name = "total_in_qty", precision = 10, scale = 3)
    private BigDecimal totalInQty;

    @ColumnDefault("0.000")
    @Column(name = "diff_qty", precision = 10, scale = 3)
    private BigDecimal diffQty;

    @Size(max = 50)
    @Column(name = "carrier", length = 50)
    private String carrier;

    @Column(name = "out_time")
    private Instant outTime;

    @Column(name = "in_time")
    private Instant inTime;

    @Column(name = "deadline")
    private Instant deadline;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "status", nullable = false)
    private Byte status;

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

    @OneToMany(mappedBy = "transferOrder", fetch = FetchType.LAZY)
    private List<TTransferItem> transferItems = new ArrayList<>();

}