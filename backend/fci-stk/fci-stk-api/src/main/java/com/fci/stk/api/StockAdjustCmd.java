package com.fci.stk.api;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 库存入库/变动入参（验收入库 type=1、退货回库 type=11 等共用）。
 *
 * @author fci
 */
@Data
@Schema(description = "库存变动入参")
public class StockAdjustCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID", example = "101")
	private Long skuId;

	@NotNull(message = "门店ID不能为空")
	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Schema(description = "批次ID，散称/批次变动必填", example = "1001")
	private Long batchId;

	@NotNull(message = "变动类型不能为空")
	@Schema(description = "变动类型：1-采购入库 2-销售扣减 3-锁定 4-释放 5-调拨入 6-调拨出 7-报损 8-转制果切 9-盘盈 10-盘亏 11-退货回库", example = "1")
	private Byte changeType;

	@NotNull(message = "变动数量不能为空")
	@Schema(description = "变动数量（带符号）", example = "200.000")
	private BigDecimal changeQty;

	@Schema(description = "来源单据类型：RECEIPT/ORDER/TRANSFER/WASTE/STOCKTAKE", example = "RECEIPT")
	private String refType;

	@Schema(description = "来源单据号", example = "GR20261208001")
	private String refNo;

	@Schema(description = "操作人ID，系统任务为空", example = "1001")
	private Long operatorEmpId;

	@Schema(description = "备注", example = "验收单 GR20261208001 入库")
	private String remark;

}