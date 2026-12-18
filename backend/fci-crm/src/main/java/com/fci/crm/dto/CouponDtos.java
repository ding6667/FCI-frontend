package com.fci.crm.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 券域出入参容器：模板维护 / 发券 / 核销 / 退券。
 */
public final class CouponDtos {

	private CouponDtos() {
	}

	@Data
	@Schema(description = "券模板创建/更新入参")
	public static class CouponTemplateCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "券名称", example = "满99减15券", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "券名称不能为空")
		private String couponName;

		@Schema(description = "券类型：1-满减 2-折扣", example = "1", defaultValue = "1")
		@NotNull(message = "券类型不能为空")
		private Integer couponType;

		@Schema(description = "减免金额（满减券）", example = "15.00")
		private BigDecimal discountAmount;

		@Schema(description = "折扣率（折扣券，0.85 表示 85 折）", example = "0.8500")
		private BigDecimal discountRate;

		@Schema(description = "使用门槛金额", example = "99.00")
		private BigDecimal thresholdAmount;

		@Schema(description = "适用范围：1-全场 2-品类 3-单品", example = "1", defaultValue = "1")
		private Integer scopeType;

		@Schema(description = "范围明细 JSON", example = "{\"categoryIds\":[3,5]}")
		private String scopeJson;

		@Schema(description = "有效期类型：1-固定区间 2-领取后 N 天", example = "2", defaultValue = "2")
		private Integer validType;

		@Schema(description = "生效时间（validType=1 必填）", example = "2026-12-01T00:00:00")
		private LocalDateTime validFrom;

		@Schema(description = "失效时间（validType=1 必填）", example = "2027-01-01T00:00:00")
		private LocalDateTime validTo;

		@Schema(description = "领取后有效天数（validType=2 必填）", example = "30")
		private Integer validDays;

		@Schema(description = "发行总量，-1 表示不限", example = "1000", defaultValue = "1000")
		private Integer totalNum = 1000;

		@Schema(description = "每人限领张数", example = "1", defaultValue = "1")
		private Integer perMemberLimit = 1;

		@Schema(description = "是否可叠加：0-不可 1-可", example = "0", defaultValue = "0")
		private Integer stackable = 0;

		@Schema(description = "适用渠道，逗号分隔；空表示全渠道", example = "APP,POS")
		private String channelLimit;

		@Schema(description = "成本承担方：MERCHANT/SUPPLIER/PLATFORM", example = "MERCHANT", defaultValue = "MERCHANT")
		private String costBearer;

		@Schema(description = "初始状态：0-草稿 1-发放中 2-已停发 3-已结束", example = "1", defaultValue = "1")
		private Integer status = 1;

	}

	@Data
	@Schema(description = "券模板分页查询条件")
	public static class CouponQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "券号", example = "C2026")
		private String couponNo;

		@Schema(description = "券名称（模糊）", example = "满减")
		private String couponName;

		@Schema(description = "券类型：1-满减 2-折扣", example = "1")
		private Integer couponType;

		@Schema(description = "状态：0-草稿 1-发放中 2-已停发 3-已结束", example = "1")
		private Integer status;

	}

	@Data
	@Schema(description = "券模板视图")
	public static class CouponVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "券模板ID", example = "1")
		private Long id;

		@Schema(description = "券号", example = "C20261201001")
		private String couponNo;

		@Schema(description = "券名称", example = "满99减15券")
		private String couponName;

		@Schema(description = "券类型：1-满减 2-折扣", example = "1")
		private Integer couponType;

		@Schema(description = "减免金额", example = "15.00")
		private BigDecimal discountAmount;

		@Schema(description = "折扣率", example = "0.8500")
		private BigDecimal discountRate;

		@Schema(description = "门槛金额", example = "99.00")
		private BigDecimal thresholdAmount;

		@Schema(description = "适用范围：1-全场 2-品类 3-单品", example = "1")
		private Integer scopeType;

		@Schema(description = "范围明细 JSON", example = "{\"categoryIds\":[3,5]}")
		private String scopeJson;

		@Schema(description = "有效期类型：1-固定区间 2-领取后 N 天", example = "2")
		private Integer validType;

		@Schema(description = "生效时间", example = "2026-12-01T00:00:00")
		private LocalDateTime validFrom;

		@Schema(description = "失效时间", example = "2027-01-01T00:00:00")
		private LocalDateTime validTo;

		@Schema(description = "领取后有效天数", example = "30")
		private Integer validDays;

		@Schema(description = "发行总量", example = "1000")
		private Integer totalNum;

		@Schema(description = "已发放", example = "320")
		private Integer issuedNum;

		@Schema(description = "已核销", example = "57")
		private Integer usedNum;

		@Schema(description = "每人限领", example = "1")
		private Integer perMemberLimit;

		@Schema(description = "是否可叠加：0-不可 1-可", example = "0")
		private Integer stackable;

		@Schema(description = "适用渠道", example = "APP,POS")
		private String channelLimit;

		@Schema(description = "成本承担方", example = "MERCHANT")
		private String costBearer;

		@Schema(description = "状态：0-草稿 1-发放中 2-已停发 3-已结束", example = "1")
		private Integer status;

		@Schema(description = "创建时间", example = "2026-12-01T09:00:00")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "发券入参")
	public static class CouponIssueCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "券模板ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "券模板ID不能为空")
		private Long couponId;

		@Schema(description = "目标会员ID列表（单次 ≤ 500）", example = "[1,2,3]", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "目标会员不能为空")
		private List<Long> memberIds;

		@Schema(description = "领取渠道：APP/小程序/POS/MKT", example = "MKT", defaultValue = "MKT")
		private String channel = "MKT";

	}

	@Data
	@Schema(description = "会员持券视图")
	public static class MemberCouponVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "持券ID", example = "10001")
		private Long id;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "券模板ID", example = "1")
		private Long couponId;

		@Schema(description = "券名称", example = "满99减15券")
		private String couponName;

		@Schema(description = "券码（唯一）", example = "MC202612090001")
		private String couponCode;

		@Schema(description = "领取时间", example = "2026-12-09T10:00:00")
		private LocalDateTime receiveTime;

		@Schema(description = "生效时间", example = "2026-12-09T10:00:00")
		private LocalDateTime validFrom;

		@Schema(description = "失效时间", example = "2027-01-08T10:00:00")
		private LocalDateTime validTo;

		@Schema(description = "门槛金额", example = "99.00")
		private BigDecimal thresholdAmount;

		@Schema(description = "实扣减免额（核销时写入）", example = "15.00")
		private BigDecimal discountAmount;

		@Schema(description = "状态：0-未使用 1-使用中 2-已使用 3-已过期 4-已退回", example = "0")
		private Integer status;

		@Schema(description = "使用时间", example = "2026-12-09T12:00:00")
		private LocalDateTime useTime;

		@Schema(description = "核销订单ID", example = "90001")
		private Long orderId;

		@Schema(description = "核销门店ID", example = "1001")
		private Long verifyStoreId;

	}

	@Data
	@Schema(description = "券核销校验入参")
	public static class CouponVerifyCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "券码", example = "MC202612090001", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "券码不能为空")
		private String couponCode;

		@Schema(description = "订单ID", example = "90001")
		private Long orderId;

		@Schema(description = "订单金额（用于门槛与折扣计算）", example = "128.00", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "订单金额不能为空")
		private BigDecimal orderAmount;

		@Schema(description = "使用渠道", example = "POS", defaultValue = "POS")
		private String channel = "POS";

		@Schema(description = "订单是否已参与活动（券不可叠加时拒绝）", example = "false", defaultValue = "false")
		private Boolean promoApplied = Boolean.FALSE;

	}

	@Data
	@Schema(description = "券核销校验结果")
	public static class CouponVerifyVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "券码", example = "MC202612090001")
		private String couponCode;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "本单实扣金额", example = "15.00")
		private BigDecimal discountAmount;

		@Schema(description = "折后应付金额", example = "113.00")
		private BigDecimal payableAmount;

	}

	@Data
	@Schema(description = "券核销确认入参")
	public static class CouponUseCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "券码", example = "MC202612090001", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "券码不能为空")
		private String couponCode;

		@Schema(description = "核销订单ID", example = "90001", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "订单ID不能为空")
		private Long orderId;

	}

	@Data
	@Schema(description = "券退回入参（仅整单退款）")
	public static class CouponRollbackCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "券码", example = "MC202612090001", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "券码不能为空")
		private String couponCode;

		@Schema(description = "退款订单ID", example = "90001", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "订单ID不能为空")
		private Long orderId;

		@Schema(description = "是否整单退款，false 时按 MKT_009 拒绝", example = "true", defaultValue = "true")
		private Boolean fullRefund = Boolean.TRUE;

		@Schema(description = "退券原因", example = "整单退货")
		private String reason;

	}

}
