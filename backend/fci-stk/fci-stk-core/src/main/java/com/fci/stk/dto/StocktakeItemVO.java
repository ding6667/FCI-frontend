package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 盘点明细视图。
 *
 * @author fci
 */
@Data
@Schema(description = "盘点明细视图")
public class StocktakeItemVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "明细ID")
	private Long id;

	@Schema(description = "SKU ID")
	private Long skuId;

	@Schema(description = "批次ID")
	private Long batchId;

	@Schema(description = "陈列位")
	private Long shelfPositionId;

	@Schema(description = "账面数量")
	private BigDecimal bookQty;

	@Schema(description = "实盘数量")
	private BigDecimal realQty;

	@Schema(description = "差异＝实盘-账面")
	private BigDecimal diffQty;

	@Schema(description = "单位成本")
	private BigDecimal unitCost;

	@Schema(description = "差异金额")
	private BigDecimal diffAmount;

	@Schema(description = "差异原因：失水/偷盗/漏扫/错绑陈列位")
	private String reason;

	@Schema(description = "处置：1-盘盈调整 2-盘亏调整 3-转报损 4-追查中")
	private Byte handleType;

}