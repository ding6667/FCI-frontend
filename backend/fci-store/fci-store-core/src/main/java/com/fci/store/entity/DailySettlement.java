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
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "t_daily_settlement")
@SQLRestriction("is_deleted = 0")
public class DailySettlement extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    private Long counterId;

    private LocalDate bizDate;

    private Integer orderCount;

    private BigDecimal receivableAmount;

    private BigDecimal receivedAmount;

    private BigDecimal cashAmount;

    private BigDecimal wechatAmount;

    private BigDecimal alipayAmount;

    private BigDecimal platformAmount;

    private BigDecimal refundAmount;

    private BigDecimal diffAmount;

    private Integer diffLevel;

    private String diffReason;

    private Long cashierEmpId;

    private Long checkerEmpId;

    private Long approvalId;

    private String signUrl;

    private Integer status;
}