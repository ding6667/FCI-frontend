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
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "t_reservation")
@SQLRestriction("is_deleted = 0")
public class Reservation extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String bookNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    private Long memberId;

    private Long skuId;

    private Long batchId;

    private BigDecimal reserveQty;

    private BigDecimal totalAmount;

    private BigDecimal depositAmount;

    private BigDecimal balanceAmount;

    private LocalDateTime pickupDeadline;

    private String pickupCode;

    private Long orderId;

    private Integer status;
}