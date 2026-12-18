package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 调拨明细视图。
 *
 * @author fci
 */
@Data
@Schema(description = "调拨明细视图")
public class TransferItemVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "明细ID")
	private Long id;

	@Schema(description = "SKU ID")
	private Long skuId;

	@Schema(description = "批次ID")
	private Long batchId;

	@Schema(description = "申请量")
	private BigDecimal applyQty;

	@Schema(description = "实发量")
	private BigDecimal outQty;

	@Schema(description = "实收量")
	private BigDecimal inQty;

	@Schema(description = "差异量")
	private BigDecimal diffQty;

	@Schema(description = "批次成本，决定调拨结算价")
	private BigDecimal costPrice;

	@Schema(description = "差异原因：运损/失水/短装")
	private String diffReason;

	@Schema(description = "差异处置：1-报损 2-向承运索赔 3-调整入库 4-追查")
	private Byte handleType;

}