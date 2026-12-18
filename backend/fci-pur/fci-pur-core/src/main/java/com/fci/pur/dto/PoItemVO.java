package com.fci.pur.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 采购订单明细行出参（含验收回写字段）。
 *
 * @author fci
 */
@Data
@Schema(description = "采购订单明细行出参")
public class PoItemVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "明细ID", example = "1")
	private Long id;

	@Schema(description = "SKU ID", example = "101")
	private Long skuId;

	@Schema(description = "要求等级：A/B/C", example = "A")
	private String gradeRequired;

	@Schema(description = "采购数量 kg/件", example = "300.000")
	private BigDecimal purchaseQty;

	@Schema(description = "含税单价", example = "12.00")
	private BigDecimal taxPrice;

	@Schema(description = "不含税单价", example = "10.62")
	private BigDecimal noTaxPrice;

	@Schema(description = "行金额", example = "3600.00")
	private BigDecimal amount;

	@Schema(description = "已到货量（验收回写）", example = "200.000")
	private BigDecimal arrivedQty;

	@Schema(description = "拒收量", example = "10.000")
	private BigDecimal rejectedQty;

	@Schema(description = "最近到货时间", example = "2026-12-09T06:30:00Z")
	private Instant lastArriveTime;

}