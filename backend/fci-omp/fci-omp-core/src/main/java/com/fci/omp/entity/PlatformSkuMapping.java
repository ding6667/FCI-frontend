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
@Table(name = "t_platform_sku_mapping")
@SQLRestriction("is_deleted = 0")
public class PlatformSkuMapping extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long platformId;

	private String platformSkuId;

	private String platformShopId;

	private Long skuId;

	private Long storeId;

	private BigDecimal platformPrice;

	private BigDecimal priceDiffLimit;

	private Integer mappingStatus;

	private LocalDateTime lastSyncTime;

	private String hangReason;

}