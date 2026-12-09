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
@Table(name = "t_platform")
@SQLRestriction("is_deleted = 0")
public class Platform extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String platformCode;

	private String platformName;

	private String apiType;

	private String appId;

	private BigDecimal commissionRate;

	private Integer autoAccept;

	private Integer syncStatus;

	private LocalDateTime lastSyncTime;

	private Integer status;

}