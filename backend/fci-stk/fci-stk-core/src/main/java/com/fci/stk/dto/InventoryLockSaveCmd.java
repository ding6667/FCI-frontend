package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 库存锁定保存入参。
 *
 * @author fci
 */
@Data
@Schema(description = "库存锁定保存入参")
public class InventoryLockSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotBlank(message = "锁定流水号不能为空")
	@Schema(description = "锁定流水号", example = "LK2026120700001")
	private String lockNo;

	@NotNull(message = "订单ID不能为空")
	@Schema(description = "订单ID（逻辑外键）", example = "1001")
	private Long orderId;

	@NotBlank(message = "订单号不能为空")
	@Schema(description = "订单号冗余，便于对账", example = "OM202612070001")
	private String orderNo;

	@NotNull(message = "批次ID不能为空")
	@Schema(description = "锁定批次", example = "1")
	private Long batchId;

	@NotNull(message = "锁定量不能为空")
	@Schema(description = "锁定量", example = "5.000")
	private BigDecimal lockQty;

}