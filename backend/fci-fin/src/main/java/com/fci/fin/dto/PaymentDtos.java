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
 * 支付域出入参容器（契约 PaymentService）。
 */
public final class PaymentDtos {

	private PaymentDtos() {
	}

	@Data
	@Schema(description = "发起支付入参")
	public static class PayCreateCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "订单ID", example = "90001", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "订单ID不能为空")
		private Long orderId;

		@Schema(description = "支付渠道：1-现金 2-微信 3-支付宝 4-银联 5-平台代收 6-会员余额 7-离线POS挂账",
				example = "2", defaultValue = "2")
		@NotNull(message = "支付渠道不能为空")
		private Integer payChannel;

		@Schema(description = "收款金额（须与订单应收一致，TODO 调订单域校验）", example = "128.00",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "收款金额不能为空")
		private BigDecimal payAmount;

		@Schema(description = "收款门店ID", example = "1001")
		private Long storeId;

		@Schema(description = "收银台ID", example = "5")
		private Long counterId;

		@Schema(description = "会员ID，散客为 0", example = "1", defaultValue = "0")
		private Long memberId = 0L;

		@Schema(description = "客户端 IP（风控用）", example = "192.168.1.20")
		private String clientIp;

		@Schema(description = "微信 JSAPI openid", example = "oUpF8uMuAJO_M2pxb1Q9zNjWeS6o")
		private String openid;

	}

	@Data
	@Schema(description = "发起支付结果")
	public static class PayCreateVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "支付流水号", example = "P20261209100001")
		private String payNo;

		@Schema(description = "支付状态：0-待支付 1-支付中 2-成功 3-失败 4-部分退款 5-全额退款", example = "1")
		private Integer payStatus;

		@Schema(description = "收款金额", example = "128.00")
		private BigDecimal payAmount;

		@Schema(description = "支付渠道", example = "2")
		private Integer payChannel;

		@Schema(description = "渠道调起参数（预下单串，现金渠道为空）", example = "{\"prepayId\":\"wx...\"}")
		private String platformParams;

		@Schema(description = "过期时间（渠道预下单有效期）", example = "2026-12-09T10:15:00")
		private LocalDateTime expireTime;

		@Schema(description = "发起时间", example = "2026-12-09T10:00:00")
		private LocalDateTime requestTime;

	}

	@Data
	@Schema(description = "支付平台回调入参")
	public static class PayCallbackCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "渠道码：WECHAT/ALIPAY/UNIONPAY/PLATFORM", example = "WECHAT", defaultValue = "WECHAT")
		private String channel;

		@Schema(description = "平台流水号", example = "4200001234202612091234567890", requiredMode = Schema.RequiredMode.REQUIRED)
		private String platformTradeNo;

		@Schema(description = "系统支付流水号（payNo）", example = "P20261209100001", requiredMode = Schema.RequiredMode.REQUIRED)
		private String outTradeNo;

		@Schema(description = "平台回调金额", example = "128.00", requiredMode = Schema.RequiredMode.REQUIRED)
		private BigDecimal amount;

		@Schema(description = "平台交易状态：SUCCESS/CLOSED/REFUND", example = "SUCCESS", defaultValue = "SUCCESS")
		private String tradeStatus;

		@Schema(description = "平台支付时间", example = "2026-12-09T10:01:03")
		private LocalDateTime paidTime;

		@Schema(description = "手续费（平台回执值）", example = "0.25")
		private BigDecimal feeAmount;

		@Schema(description = "验签参数（TODO 渠道 SDK 验签）", example = "sign-demo")
		private String sign;

		@Schema(description = "平台原始报文（落 t_payment.callback_json）", example = "{\"trade_state\":\"SUCCESS\"}")
		private String rawBody;

	}

	@Data
	@Schema(description = "退款入参")
	public static class RefundCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "原支付流水ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "支付流水ID不能为空")
		private Long payId;

		@Schema(description = "退款金额（≤ 已收 - 已退）", example = "28.00", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "退款金额不能为空")
		private BigDecimal amount;

		@Schema(description = "幂等键，建议「订单号+行号+序号」", example = "R90001-1-1", requiredMode = Schema.RequiredMode.REQUIRED)
		private String idempotentKey;

		@Schema(description = "退款原因", example = "整单退货")
		private String reason;

	}

	@Data
	@Schema(description = "支付流水视图")
	public static class PaymentVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "流水ID", example = "1")
		private Long id;

		@Schema(description = "支付流水号", example = "P20261209100001")
		private String payNo;

		@Schema(description = "订单ID", example = "90001")
		private Long orderId;

		@Schema(description = "门店ID", example = "1001")
		private Long storeId;

		@Schema(description = "收银台ID", example = "5")
		private Long counterId;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "平台流水号", example = "4200001234202612091234567890")
		private String platformTradeNo;

		@Schema(description = "支付渠道", example = "2")
		private Integer payChannel;

		@Schema(description = "收款金额", example = "128.00")
		private BigDecimal payAmount;

		@Schema(description = "手续费", example = "0.25")
		private BigDecimal feeAmount;

		@Schema(description = "到账净额", example = "127.75")
		private BigDecimal netAmount;

		@Schema(description = "累计退款", example = "28.00")
		private BigDecimal refundAmount;

		@Schema(description = "支付状态：0-待支付 1-支付中 2-成功 3-失败 4-部分退款 5-全额退款", example = "2")
		private Integer payStatus;

		@Schema(description = "对账状态：0-待对账 1-已平 2-差异 3-挂账", example = "0")
		private Integer reconStatus;

		@Schema(description = "发起时间", example = "2026-12-09T10:00:00")
		private LocalDateTime requestTime;

		@Schema(description = "回调时间", example = "2026-12-09T10:01:03")
		private LocalDateTime callbackTime;

		@Schema(description = "记账时间", example = "2026-12-09T10:00:00")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "日结实收查询条件")
	public static class SumQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "门店ID", example = "1001", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "门店ID不能为空")
		private Long storeId;

		@Schema(description = "营业日期", example = "2026-12-09", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "营业日期不能为空")
		private LocalDate bizDate;

		@Schema(description = "支付渠道，空表示全部", example = "2")
		private Integer channel;

	}

}
