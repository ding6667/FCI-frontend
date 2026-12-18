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
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "t_shift_handover")
@SQLRestriction("is_deleted = 0")
public class ShiftHandover extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counter_id", nullable = false)
    private Counter counter;

    private LocalDate shiftDate;

    private String shiftTime;

    private Long fromEmpId;

    private Long toEmpId;

    private BigDecimal handoverCash;

    private BigDecimal saleAmount;

    private BigDecimal cashAmount;

    private BigDecimal diffAmount;

    private String ticketNoList;

    private Long checkerEmpId;

    private LocalDateTime signTime;

    private Integer status;
}