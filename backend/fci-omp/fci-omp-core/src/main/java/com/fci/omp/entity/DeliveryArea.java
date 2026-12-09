package com.fci.omp.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "t_delivery_area")
@SQLRestriction("is_deleted = 0")
public class DeliveryArea extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long storeId;

    private String areaCode;

    private String areaName;

    @JdbcTypeCode(SqlTypes.JSON)
    private String polygonJson;

    private BigDecimal radiusKm;

    private BigDecimal deliveryFee;

    private BigDecimal freeThreshold;

    private Integer promiseMinutes;

    private Integer peakPromiseMinutes;

    private String riderStrategy;

    private String timeSlots;

    private Integer status;
}