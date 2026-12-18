package com.fci.store.entity;

import com.fci.common.entity.CreateOnlyEntity;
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

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "t_weighing_record")
public class WeighingRecord extends CreateOnlyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String weighNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counter_id")
    private Counter counter;

    private Long orderId;

    private Long orderItemId;

    private Long skuId;

    private Long batchId;

    private Integer weighSource;

    private BigDecimal grossWeight;

    private BigDecimal tareWeight;

    private BigDecimal netWeight;

    private BigDecimal unitPrice;

    private BigDecimal calcAmount;

    private BigDecimal diffAmount;

    private Integer diffFlag;

    private String scaleNo;

    private Long operatorEmpId;

    private Long approvalId;

}