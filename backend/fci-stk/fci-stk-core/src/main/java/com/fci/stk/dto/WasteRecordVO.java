package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 报损与转制果切记录视图。
 *
 * @author fci
 */
@Data
@Schema(description = "报损与转制果切记录视图")
public class WasteRecordVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "报损记录ID")
	private Long id;

	@Schema(description = "报损/转制单号")
	private String wasteNo;

	@Schema(description = "门店ID")
	private Long storeId;

	@Schema(description = "原SKU")
	private Long skuId;

	@Schema(description = "批次ID")
	private Long batchId;

	@Schema(description = "转制产出的果切SKU")
	private Long targetSkuId;

	@Schema(description = "类型：1-报损 2-折价转制果切 3-过期下架 4-运损 5-盘点损失 6-试吃")
	private Byte wasteType;

	@Schema(description = "损耗数量")
	private BigDecimal wasteQty;

	@Schema(description = "损耗净重kg")
	private BigDecimal netWeight;

	@Schema(description = "批次成本")
	private BigDecimal unitCost;

	@Schema(description = "损耗金额（进入BI损耗率分子）")
	private BigDecimal wasteAmount;

	@Schema(description = "原因码：ROT/CRUSH/EXPIRED/MISMATCH")
	private String reasonCode;

	@Schema(description = "照片凭证")
	private String evidenceUrl;

	@Schema(description = "审批单（BR-07/BR-14）")
	private Long approvalId;

	@Schema(description = "经办人")
	private Long operatorEmpId;

	@Schema(description = "发生时间")
	private Instant occurTime;

	@Schema(description = "处置状态：0-待处理 1-已下账 2-已转制 3-已索赔")
	private Byte handleStatus;

	@Schema(description = "创建时间")
	private Instant createTime;

	@Schema(description = "更新时间")
	private Instant updateTime;

}