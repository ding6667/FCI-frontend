package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 库存变动流水保存入参。
 *
 * @author fci
 */
@Data
@Schema(description = "库存变动流水保存入参")
public class InventoryLogCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@NotNull(message = "门店ID不能为空")
	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Schema(description = "批次ID，散称/批次变动必填", example = "1")
	private Long batchId;

	@NotNull(message = "变动类型不能为空")
	@Schema(description = "变动类型：1-采购入库 2-销售扣减 3-锁定 4-释放 5-调拨入 6-调拨出 7-报损 8-转制果切 9-盘盈 10-盘亏 11-退货回库", example = "1")
	private Byte changeType;

	@NotNull(message = "变动前数量不能为空")
	@Schema(description = "变动前数量", example = "100.000")
	private BigDecimal beforeQty;

	@NotNull(message = "变动数量不能为空")
	@Schema(description = "变动数量（带符号）", example = "50.000")
	private BigDecimal changeQty;

	@NotNull(message = "变动后数量不能为空")
	@Schema(description = "变动后数量", example = "150.000")
	private BigDecimal afterQty;

	@Schema(description = "来源单据类型：ORDER/TRANSFER/RECEIPT/WASTE/STOCKTAKE", example = "ORDER")
	private String refType;

	@Schema(description = "来源单据号", example = "OM202612070001")
	private String refNo;

	@Schema(description = "操作人，系统任务为空", example = "1")
	private Long operatorEmpId;

	@Schema(description = "备注")
	private String remark;

}