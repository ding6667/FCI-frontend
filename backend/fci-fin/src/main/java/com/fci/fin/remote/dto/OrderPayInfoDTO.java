package com.fci.fin.remote.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 【TODO-跨模块】订单域返回的支付要素。
 */
@Data
@Schema(description = "订单支付要素（订单域提供，TODO）")
public class OrderPayInfoDTO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "订单ID", example = "90001")
	private Long orderId;

	@Schema(description = "订单号", example = "ORD202612090001")
	private String orderNo;

	@Schema(description = "订单状态：0-待支付 1-已支付 ...", example = "0")
	private Integer status;

	@Schema(description = "应收金额", example = "128.00")
	private BigDecimal receivableAmount;

	@Schema(description = "门店ID", example = "1001")
	private Long storeId;

	@Schema(description = "会员ID，散客为 0", example = "1")
	private Long memberId;

}
