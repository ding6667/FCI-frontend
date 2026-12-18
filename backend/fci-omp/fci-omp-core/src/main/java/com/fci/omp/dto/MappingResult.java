package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 平台订单行映射解析结果。
 */
@Data
@Schema(description = "平台订单映射解析结果")
public class MappingResult {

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

	@Schema(description = "映射状态：1-已映射 2-挂起", defaultValue = "1", example = "1")
	private Integer mappingStatus;

}