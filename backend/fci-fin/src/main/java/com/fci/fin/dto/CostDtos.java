package com.fci.fin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * SKU 成本域出入参容器。
 */
public final class CostDtos {

	private CostDtos() {
	}

	@Data
	@Schema(description = "成本登记/调整入参")
	public static class SkuCostCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "SKU ID", example = "20001", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "SKU不能为空")
		private Long skuId;

		@Schema(description = "门店ID，0 为全店口径", example = "0", defaultValue = "0")
		private Long storeId = 0L;

		@Schema(description = "批次ID（批次实际成本快照）", example = "30001")
		private Long batchId;

		@Schema(description = "成本口径：1-采购到货 2-移动加权 3-转制分摊 4-调拨入账", example = "1",
				defaultValue = "1")
		@NotNull(message = "成本口径不能为空")
		private Integer costType = 1;

		@Schema(description = "本次成本价", example = "6.80", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "成本价不能为空")
		private BigDecimal costPrice;

		@Schema(description = "变动原因", example = "产地涨价")
		private String changeReason;

		@Schema(description = "来源单号：验收单/调拨单", example = "GR20261208001")
		private String refNo;

		@Schema(description = "生效日", example = "2026-12-09", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "生效日不能为空")
		private LocalDate effectiveDate;

	}

	@Data
	@Schema(description = "成本查询条件")
	public static class SkuCostQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "SKU ID", example = "20001")
		private Long skuId;

		@Schema(description = "门店ID", example = "1001")
		private Long storeId;

		@Schema(description = "成本口径：1-采购到货 2-移动加权 3-转制分摊 4-调拨入账", example = "1")
		private Integer costType;

	}

	@Data
	@Schema(description = "成本记录视图")
	public static class SkuCostVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "记录ID", example = "1")
		private Long id;

		@Schema(description = "SKU ID", example = "20001")
		private Long skuId;

		@Schema(description = "门店ID", example = "0")
		private Long storeId;

		@Schema(description = "批次ID", example = "30001")
		private Long batchId;

		@Schema(description = "成本口径", example = "1")
		private Integer costType;

		@Schema(description = "本次成本", example = "6.80")
		private BigDecimal costPrice;

		@Schema(description = "上次成本", example = "6.20")
		private BigDecimal prevCostPrice;

		@Schema(description = "变动原因", example = "产地涨价")
		private String changeReason;

		@Schema(description = "来源单号", example = "GR20261208001")
		private String refNo;

		@Schema(description = "生效日", example = "2026-12-09")
		private LocalDate effectiveDate;

		@Schema(description = "审批单ID（涨幅超阈值时待审批，TODO 员工域）", example = "88")
		private Long approvalId;

		@Schema(description = "创建时间", example = "2026-12-09T08:00:00")
		private LocalDateTime createTime;

	}

}
