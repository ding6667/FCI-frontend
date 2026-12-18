package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 平台商品价差巡检视图。
 */
@Data
@Schema(description = "平台商品价差视图")
public class PriceDiffVO {

	@Schema(description = "映射ID", defaultValue = "1", example = "1")
	private Long mappingId;

	@Schema(description = "平台ID", defaultValue = "1", example = "1")
	private Long platformId;

	@Schema(description = "平台侧商品/SKU标识", defaultValue = "MT-SKU-001", example = "MT-SKU-001")
	private String platformSkuId;

	@Schema(description = "本地SKU ID", defaultValue = "1", example = "1")
	private Long skuId;

	@Schema(description = "本地门店ID", defaultValue = "1", example = "1")
	private Long storeId;

	@Schema(description = "平台标价", defaultValue = "0.00", example = "9.90")
	private BigDecimal platformPrice;

	@Schema(description = "本地价（ART 未接入时为空）", defaultValue = "0.00", example = "9.90")
	private BigDecimal localPrice;

	@Schema(description = "价差金额", defaultValue = "0.00", example = "0.00")
	private BigDecimal diffAmount;

	@Schema(description = "允许价差", defaultValue = "2.00", example = "2.00")
	private BigDecimal priceDiffLimit;

	@Schema(description = "映射状态：1-已映射 2-挂起", defaultValue = "2", example = "2")
	private Integer mappingStatus;

	@Schema(description = "挂起原因", defaultValue = "价差超限", example = "价差超限")
	private String hangReason;

}