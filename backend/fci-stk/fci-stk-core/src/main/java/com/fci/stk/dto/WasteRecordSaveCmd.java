package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 报损与转制果切记录保存入参。
 *
 * @author fci
 */
@Data
@Schema(description = "报损与转制果切记录保存入参")
public class WasteRecordSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotBlank(message = "报损单号不能为空")
	@Schema(description = "报损/转制单号", example = "WS2026120700001")
	private String wasteNo;

	@NotNull(message = "门店ID不能为空")
	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "原SKU", example = "1")
	private Long skuId;

	@NotNull(message = "批次ID不能为空")
	@Schema(description = "批次ID", example = "1")
	private Long batchId;

	@Schema(description = "转制产出的果切SKU（转制时必填）", example = "2")
	private Long targetSkuId;

	@NotNull(message = "类型不能为空")
	@Schema(description = "类型：1-报损 2-折价转制果切 3-过期下架 4-运损 5-盘点损失 6-试吃", example = "1")
	private Byte wasteType;

	@NotNull(message = "损耗数量不能为空")
	@Schema(description = "损耗数量", example = "5.000")
	private BigDecimal wasteQty;

	@Schema(description = "损耗净重kg", example = "2.500")
	private BigDecimal netWeight;

	@Schema(description = "原因码：ROT/CRUSH/EXPIRED/MISMATCH", example = "ROT")
	private String reasonCode;

	@Schema(description = "照片凭证（超额报损必须留证）", example = "waste-1001.jpg")
	private String evidenceUrl;

	@NotNull(message = "审批单不能为空")
	@Schema(description = "审批单（BR-07/BR-14）", example = "1")
	private Long approvalId;

	@NotNull(message = "经办人不能为空")
	@Schema(description = "经办人", example = "1")
	private Long operatorEmpId;

	@NotNull(message = "发生时间不能为空")
	@Schema(description = "发生时间", example = "2026-12-07T10:00:00Z")
	private Instant occurTime;

}