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
@Table(name = "t_supplier", schema = "fci_pur")
public class TSupplier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 20)
    @NotNull
    @Column(name = "supplier_code", nullable = false, length = 20)
    private String supplierCode;

    @Size(max = 100)
    @NotNull
    @Column(name = "supplier_name", nullable = false, length = 100)
    private String supplierName;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "supplier_type", nullable = false)
    private Byte supplierType;

    @Size(max = 50)
    @Column(name = "contact_person", length = 50)
    private String contactPerson;

    @Size(max = 20)
    @Column(name = "contact_phone", length = 20)
    private String contactPhone;

    @Size(max = 30)
    @Column(name = "tax_no", length = 30)
    private String taxNo;

    @Size(max = 100)
    @Column(name = "main_origin", length = 100)
    private String mainOrigin;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "credit_days", nullable = false)
    private Integer creditDays;

    @Column(name = "quote_discount", precision = 5, scale = 4)
    private BigDecimal quoteDiscount;

    @Column(name = "qualification_expire_date")
    private LocalDate qualificationExpireDate;

    @Column(name = "cooperation_score", precision = 5, scale = 2)
    private BigDecimal cooperationScore;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "coop_status", nullable = false)
    private Byte coopStatus;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "audit_status", nullable = false)
    private Byte auditStatus;

    @Size(max = 255)
    @Column(name = "remark")
    private String remark;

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