package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 调拨申请入参（BR-10 可调量、BR-11 效期约束）。
 *
 * @author fci
 */
@Data
@Schema(description = "调拨申请入参")
public class TransferApplyCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "调出门店不能为空")
	@Schema(description = "调出门店ID（门店域，校验为 TODO 占位）", example = "1")
	private Long fromStoreId;

	@NotNull(message = "调入门店不能为空")
	@Schema(description = "调入门店ID（门店域，校验为 TODO 占位）", example = "2")
	private Long toStoreId;

	@Schema(description = "类型：1-店间调拨 2-仓到店 3-退仓 4-果切转制领用", example = "1")
	private Byte transferType;

	@Schema(description = "申请原因：缺货/临期消化/陈列调整", example = "临期消化")
	private String applyReason;

	@Schema(description = "效期约束：调入后须在到期前售完", example = "2026-12-14T00:00:00Z")
	private Instant deadline;

	@Schema(description = "承运方式/自提", example = "店间自提")
	private String carrier;

	@NotEmpty(message = "调拨明细不能为空")
	@Schema(description = "调拨明细（按批次）", example = "[]")
	private List<TransferApplyItem> items;

	/**
	 * 调拨明细行。
	 */
	@Data
	@Schema(description = "调拨明细行")
	public static class TransferApplyItem implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@NotNull(message = "批次ID不能为空")
		@Schema(description = "批次ID，调拨以批次为最小单位", example = "1001")
		private Long batchId;

		@NotNull(message = "SKU ID不能为空")
		@Schema(description = "SKU ID", example = "101")
		private Long skuId;

		@NotNull(message = "申请量不能为空")
		@Schema(description = "申请量 kg", example = "50.000")
		private BigDecimal applyQty;

	}

}