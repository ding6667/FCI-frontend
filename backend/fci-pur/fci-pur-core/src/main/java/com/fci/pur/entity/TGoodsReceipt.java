package com.fci.pur.entity;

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
@Table(name = "t_goods_receipt", schema = "fci_pur")
public class TGoodsReceipt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "po_id")
    private Long poId;

    @NotNull
    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Size(max = 32)
    @NotNull
    @Column(name = "receipt_no", nullable = false, length = 32)
    private String receiptNo;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @NotNull
    @NotNull
    @Column(name = "arrive_time", nullable = false)
    private Instant arriveTime;

    @Size(max = 20)
    @Column(name = "vehicle_no", length = 20)
    private String vehicleNo;

    @Column(name = "cold_chain_temp", precision = 5, scale = 2)
    private BigDecimal coldChainTemp;

    @Column(name = "total_gross_weight", precision = 10, scale = 3)
    private BigDecimal totalGrossWeight;

    @Column(name = "total_tare_weight", precision = 10, scale = 3)
    private BigDecimal totalTareWeight;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "total_net_weight", nullable = false, precision = 10, scale = 3)
    private BigDecimal totalNetWeight;

    @Column(name = "total_amount", precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "cert_check_status", nullable = false)
    private Byte certCheckStatus;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "status", nullable = false)
    private Byte status;

    @Size(max = 255)
    @Column(name = "reject_reason")
    private String rejectReason;

    @NotNull
    @Column(name = "operator_emp_id", nullable = false)
    private Long operatorEmpId;

    @Column(name = "approver_emp_id")
    private Long approverEmpId;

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