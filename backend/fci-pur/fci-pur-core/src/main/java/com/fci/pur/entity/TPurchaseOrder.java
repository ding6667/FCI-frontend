package com.fci.pur.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "t_purchase_order", schema = "fci_pur")
public class TPurchaseOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Size(max = 32)
    @NotNull
    @Column(name = "po_no", nullable = false, length = 32)
    private String poNo;

    @NotNull
    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "order_type", nullable = false)
    private Byte orderType;

    @Size(max = 50)
    @Column(name = "suggest_source", length = 50)
    private String suggestSource;

    @NotNull
    @Column(name = "expect_arrive_date", nullable = false)
    private LocalDate expectArriveDate;

    @Size(max = 30)
    @Column(name = "arrive_window", length = 30)
    private String arriveWindow;

    @NotNull
    @ColumnDefault("0.00")
    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @ColumnDefault("0.00")
    @Column(name = "tax_amount", precision = 10, scale = 2)
    private BigDecimal taxAmount;

    @ColumnDefault("0.00")
    @Column(name = "freight_amount", precision = 10, scale = 2)
    private BigDecimal freightAmount;

    @ColumnDefault("0.00")
    @Column(name = "arrived_amount", precision = 10, scale = 2)
    private BigDecimal arrivedAmount;

    @Column(name = "credit_days")
    private Integer creditDays;

    @Column(name = "approval_id")
    private Long approvalId;

    @NotNull
    @Column(name = "creator_emp_id", nullable = false)
    private Long creatorEmpId;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "status", nullable = false)
    private Byte status;

    @Size(max = 255)
    @Column(name = "cancel_reason")
    private String cancelReason;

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