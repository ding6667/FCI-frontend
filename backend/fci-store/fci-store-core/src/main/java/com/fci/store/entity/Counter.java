package com.fci.store.entity;

import com.fci.common.entity.AuditEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "t_counter")
@SQLRestriction("is_deleted = 0")
public class Counter extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    private String counterCode;

    private String counterName;

    private Integer counterType;

    private String deviceNo;

    private String scaleNo;

    private String printerNo;

    private Integer offlineCapable;

    private Integer status;

    @JsonIgnore
    @OneToMany(mappedBy = "counter", fetch = FetchType.LAZY)
    private List<CounterShift> counterShifts = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "counter", fetch = FetchType.LAZY)
    private List<CashierShiftDetail> cashierShiftDetails = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "counter", fetch = FetchType.LAZY)
    private List<ShiftHandover> shiftHandovers = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "counter", fetch = FetchType.LAZY)
    private List<WeighingRecord> weighingRecords = new ArrayList<>();
}