package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 盘点明细保存入参。
 *
 * @author fci
 */
@Data
@Schema(description = "盘点明细保存入参")
public class StocktakeItemCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@NotNull(message = "批次ID不能为空")
	@Schema(description = "批次ID", example = "1")
	private Long batchId;

	@Schema(description = "陈列位", example = "1")
	private Long shelfPositionId;

	@NotNull(message = "账面数量不能为空")
	@Schema(description = "账面数量", example = "100.000")
	private BigDecimal bookQty;

	@NotNull(message = "实盘数量不能为空")
	@Schema(description = "实盘数量", example = "98.000")
	private BigDecimal realQty;

	@Schema(description = "差异原因：失水/偷盗/漏扫/错绑陈列位")
	private String reason;

}