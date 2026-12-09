package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 库存汇总保存入参。
 *
 * @author fci
 */
@Data
@Schema(description = "库存汇总保存入参")
public class InventorySaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@NotNull(message = "门店ID不能为空")
	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Schema(description = "后仓库存（未上架）", example = "50.000")
	private BigDecimal warehouseQty;

	@Schema(description = "在架库存（可销售）", example = "30.000")
	private BigDecimal shelfQty;

	@Schema(description = "安全余量快照（BR-03）", example = "10.000")
	private BigDecimal safetyQty;

}