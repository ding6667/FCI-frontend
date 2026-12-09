package com.fci.store.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "t_food_safety_ledger")
@SQLRestriction("is_deleted = 0")
public class FoodSafetyLedger extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    private String ledgerType;

    private LocalDate bizDate;

    private Long skuId;

    private Long batchId;

    @JdbcTypeCode(SqlTypes.JSON)
    private String recordJson;

    private Long operatorEmpId;

    private Long checkerEmpId;

    private Integer checkResult;

    private String attachmentUrl;
}