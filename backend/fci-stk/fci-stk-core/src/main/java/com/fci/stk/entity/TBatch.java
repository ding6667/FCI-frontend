package com.fci.stk.entity;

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
@Table(name = "t_batch", schema = "fci_stk")
public class TBatch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 18)
    @NotNull
    @Column(name = "batch_no", nullable = false, length = 18)
    private String batchNo;

    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "shelf_position_id")
    private Long shelfPositionId;

    @Column(name = "receipt_id")
    private Long receiptId;

    @Column(name = "po_id")
    private Long poId;

    @NotNull
    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Size(max = 10)
    @Column(name = "grade", length = 10)
    private String grade;

    @NotNull
    @Column(name = "in_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal inQty;

    @NotNull
    @Column(name = "available_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal availableQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "locked_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal lockedQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "sold_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal soldQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "waste_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal wasteQty;

    @Column(name = "production_date")
    private LocalDate productionDate;

    @NotNull
    @Column(name = "expire_date", nullable = false)
    private LocalDate expireDate;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "remaining_days", nullable = false)
    private Integer remainingDays;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "near_expiry_flag", nullable = false)
    private Byte nearExpiryFlag;

    @Column(name = "discount_rate", precision = 5, scale = 4)
    private BigDecimal discountRate;

    @Column(name = "cost_price", precision = 10, scale = 2)
    private BigDecimal costPrice;

    @Column(name = "check_time")
    private Instant checkTime;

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

    @OneToMany(mappedBy = "batch", fetch = FetchType.LAZY)
    private List<TInventoryLock> inventoryLocks = new ArrayList<>();

    @OneToMany(mappedBy = "batch", fetch = FetchType.LAZY)
    private List<TInventoryLog> inventoryLogs = new ArrayList<>();

    @OneToMany(mappedBy = "batch", fetch = FetchType.LAZY)
    private List<TTransferItem> transferItems = new ArrayList<>();

    @OneToMany(mappedBy = "batch", fetch = FetchType.LAZY)
    private List<TStocktakeItem> stocktakeItems = new ArrayList<>();

    @OneToMany(mappedBy = "batch", fetch = FetchType.LAZY)
    private List<TWasteRecord> wasteRecords = new ArrayList<>();

}