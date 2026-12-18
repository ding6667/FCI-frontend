package com.fci.pur.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 采购订单明细行入参（BR-08 等级要求）。
 *
 * @author fci
 */
@Data
@Schema(description = "采购订单明细行入参")
public class PoItemCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID（商品域，校验为 TODO 占位）", example = "101")
	private Long skuId;

	@Schema(description = "要求等级：A/B/C", example = "A")
	private String gradeRequired;

	@NotNull(message = "采购数量不能为空")
	@Schema(description = "采购数量 kg/件", example = "300.000")
	private BigDecimal purchaseQty;

	@NotNull(message = "含税单价不能为空")
	@Schema(description = "含税单价", example = "12.00")
	private BigDecimal taxPrice;

	@Schema(description = "不含税单价", example = "10.62")
	private BigDecimal noTaxPrice;

	@Schema(description = "行金额，空则按数量×单价计算", example = "3600.00")
	private BigDecimal amount;

}