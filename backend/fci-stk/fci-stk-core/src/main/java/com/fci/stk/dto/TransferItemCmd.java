package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 调拨明细保存入参（按批次）。
 *
 * @author fci
 */
@Data
@Schema(description = "调拨明细保存入参")
public class TransferItemCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@NotNull(message = "批次ID不能为空")
	@Schema(description = "批次ID，调拨以批次为最小单位", example = "1")
	private Long batchId;

	@NotNull(message = "申请量不能为空")
	@Schema(description = "申请量", example = "10.000")
	private BigDecimal applyQty;

	@Schema(description = "实发量", example = "10.000")
	private BigDecimal outQty;

	@Schema(description = "实收量", example = "9.500")
	private BigDecimal inQty;

	@Schema(description = "差异量（运损短少）", example = "0.500")
	private BigDecimal diffQty;

	@Schema(description = "批次成本，决定调拨结算价", example = "8.50")
	private BigDecimal costPrice;

	@Schema(description = "差异原因：运损/失水/短装")
	private String diffReason;

	@Schema(description = "差异处置：1-报损 2-向承运索赔 3-调整入库 4-追查", example = "1")
	private Byte handleType;

}