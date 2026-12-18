package com.fci.store.entity;

import com.fci.common.entity.AuditEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "t_store")
@SQLRestriction("is_deleted = 0")
public class Store extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String storeCode;

    private String storeName;

    private String region;

    private String address;

    private BigDecimal longitude;

    private BigDecimal latitude;

    private String contactPhone;

    private Integer storeType;

    @Column(name = "area_m2")
    private BigDecimal areaM2;

    private String businessHours;

    private LocalDate openDate;

    private Long managerEmpId;

    private Integer supportsDelivery;

    private Integer supportsPickup;

    private Integer status;

    @JsonIgnore
    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY)
    private List<StoreLicense> licenses = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY)
    private List<FoodSafetyLedger> foodSafetyLedgers = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY)
    private List<Counter> counters = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY)
    private List<CounterShift> counterShifts = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY)
    private List<ShiftHandover> shiftHandovers = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY)
    private List<WeighingRecord> weighingRecords = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY)
    private List<DailySettlement> dailySettlements = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY)
    private List<Reservation> reservations = new ArrayList<>();
}