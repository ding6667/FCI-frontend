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

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "t_store_license")
@SQLRestriction("is_deleted = 0")
public class StoreLicense extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    private String licenseType;

    private String licenseNo;

    private String issueOrg;

    private LocalDate validFrom;

    private LocalDate validTo;

    private String fileUrl;

    private Integer verifyStatus;

    private LocalDate lastCheckDate;

    private LocalDate regulatorCheckDate;

    private Integer warnDays;
}