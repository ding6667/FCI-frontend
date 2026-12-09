package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 库存变动流水视图。
 *
 * @author fci
 */
@Data
@Schema(description = "库存变动流水视图")
public class InventoryLogVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "流水ID")
	private Long id;

	@Schema(description = "SKU ID")
	private Long skuId;

	@Schema(description = "门店ID")
	private Long storeId;

	@Schema(description = "批次ID")
	private Long batchId;

	@Schema(description = "变动类型：1-采购入库 2-销售扣减 3-锁定 4-释放 5-调拨入 6-调拨出 7-报损 8-转制果切 9-盘盈 10-盘亏 11-退货回库")
	private Byte changeType;

	@Schema(description = "变动前数量")
	private BigDecimal beforeQty;

	@Schema(description = "变动数量（带符号）")
	private BigDecimal changeQty;

	@Schema(description = "变动后数量")
	private BigDecimal afterQty;

	@Schema(description = "来源单据类型：ORDER/TRANSFER/RECEIPT/WASTE/STOCKTAKE")
	private String refType;

	@Schema(description = "来源单据号")
	private String refNo;

	@Schema(description = "操作人")
	private Long operatorEmpId;

	@Schema(description = "备注")
	private String remark;

	@Schema(description = "发生时间")
	private Instant createTime;

}