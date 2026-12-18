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
@Table(name = "t_receipt_item", schema = "fci_pur")
public class TReceiptItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "receipt_id", nullable = false)
    private Long receiptId;

    @NotNull
    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @Size(max = 10)
    @NotNull
    @Column(name = "grade", nullable = false, length = 10)
    private String grade;

    @NotNull
    @Column(name = "gross_weight", nullable = false, precision = 10, scale = 3)
    private BigDecimal grossWeight;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "tare_weight", nullable = false, precision = 10, scale = 3)
    private BigDecimal tareWeight;

    @NotNull
    @Column(name = "net_weight", nullable = false, precision = 10, scale = 3)
    private BigDecimal netWeight;

    @ColumnDefault("0.000")
    @Column(name = "deduction_weight", precision = 10, scale = 3)
    private BigDecimal deductionWeight;

    @Column(name = "qualified_ratio", precision = 5, scale = 4)
    private BigDecimal qualifiedRatio;

    @Column(name = "unit_price", precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "amount", precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "batch_id")
    private Long batchId;

    @ColumnDefault("0.000")
    @Column(name = "reject_weight", precision = 10, scale = 3)
    private BigDecimal rejectWeight;

    @Size(max = 30)
    @Column(name = "issue_type", length = 30)
    private String issueType;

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