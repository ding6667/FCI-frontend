package com.fci.omp.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "t_channel_alloc")
@SQLRestriction("is_deleted = 0")
public class ChannelAlloc extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long skuId;

    private Long storeId;

    private String channel;

    private BigDecimal allocRatio;

    private BigDecimal totalAvailable;

    private BigDecimal allocQty;

    private BigDecimal lockedQty;

    private BigDecimal sellableQty;

    private Integer conservativeFlag;

    private Integer syncStatus;

    private LocalDateTime syncTime;

    private String failReason;
}