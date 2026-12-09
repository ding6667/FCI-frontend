package com.fci.crm.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 会员域出入参容器：注册 / 更新 / 分页 / 积分。
 */
public final class MemberDtos {

	private MemberDtos() {
	}

	@Data
	@Schema(description = "会员注册入参")
	public static class MemberRegisterCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "手机号（唯一，会员号取后 8 位）", example = "13800138000", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "手机号不能为空")
		@Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
		private String phone;

		@Schema(description = "昵称", example = "果粉小韩")
		private String nickname;

		@Schema(description = "真实姓名", example = "韩德沛")
		private String realName;

		@Schema(description = "性别：0-未知 1-男 2-女", example = "1")
		private Integer gender;

		@Schema(description = "生日（用于生日券发放）", example = "2003-06-18")
		private LocalDate birthday;

		@Schema(description = "注册渠道：APP/小程序/POS/WEB", example = "POS", defaultValue = "POS")
		private String registerChannel;

		@Schema(description = "注册门店ID，散客线上注册可为空", example = "1001")
		private Long registerStoreId;

	}

	@Data
	@Schema(description = "会员资料更新入参")
	public static class MemberUpdateCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "昵称", example = "果粉小韩")
		private String nickname;

		@Schema(description = "真实姓名", example = "韩德沛")
		private String realName;

		@Schema(description = "性别：0-未知 1-男 2-女", example = "1")
		private Integer gender;

		@Schema(description = "生日", example = "2003-06-18")
		private LocalDate birthday;

		@Schema(description = "备注", example = "门店大客户")
		private String remark;

	}

	@Data
	@Schema(description = "会员分页查询条件")
	public static class MemberQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "手机号（模糊）", example = "138")
		private String phone;

		@Schema(description = "会员号（模糊）", example = "M1380013")
		private String memberNo;

		@Schema(description = "等级编码", example = "GOLD")
		private String levelCode;

		@Schema(description = "状态：0-冻结 1-正常 2-已注销", example = "1")
		private Integer status;

	}

	@Data
	@Schema(description = "会员视图")
	public static class MemberVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "会员ID", example = "1")
		private Long id;

		@Schema(description = "会员号", example = "M13800138")
		private String memberNo;

		@Schema(description = "手机号", example = "13800138000")
		private String phone;

		@Schema(description = "昵称", example = "果粉小韩")
		private String nickname;

		@Schema(description = "真实姓名", example = "韩德沛")
		private String realName;

		@Schema(description = "性别：0-未知 1-男 2-女", example = "1")
		private Integer gender;

		@Schema(description = "生日", example = "2003-06-18")
		private LocalDate birthday;

		@Schema(description = "等级编码", example = "GOLD")
		private String levelCode;

		@Schema(description = "等级名称", example = "黄金会员")
		private String levelName;

		@Schema(description = "可用积分", example = "620")
		private Integer pointsBalance;

		@Schema(description = "累计积分", example = "2380")
		private Integer pointsTotal;

		@Schema(description = "成长值", example = "980")
		private Integer growthValue;

		@Schema(description = "注册渠道", example = "POS")
		private String registerChannel;

		@Schema(description = "注册门店ID", example = "1001")
		private Long registerStoreId;

		@Schema(description = "注册时间", example = "2026-03-01T10:20:30")
		private LocalDateTime registerTime;

		@Schema(description = "最近下单时间", example = "2026-12-01T18:05:00")
		private LocalDateTime lastOrderTime;

		@Schema(description = "累计订单数", example = "42")
		private Integer orderCount;

		@Schema(description = "累计消费额（元）", example = "3650.50")
		private BigDecimal totalAmount;

		@Schema(description = "信用分（默认 60）", example = "80")
		private Integer creditScore;

		@Schema(description = "状态：0-冻结 1-正常 2-已注销", example = "1")
		private Integer status;

		@Schema(description = "注销时间", example = "2026-12-01T09:00:00")
		private LocalDateTime cancelTime;

		@Schema(description = "备注", example = "门店大客户")
		private String remark;

		@Schema(description = "创建时间", example = "2026-03-01T10:20:30")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "积分变动入参（人工调整 / 内部记账共用）")
	public static class PointsChangeCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "变动积分，正数增加负数扣减", example = "100", requiredMode = Schema.RequiredMode.REQUIRED)
		private Integer pointsChange;

		@Schema(description = "变动类型：1-消费获积 2-退款扣回 3-积分兑换 4-过期清零 5-人工调整 6-赔付赠送",
				example = "5", defaultValue = "5")
		private Integer changeType = 5;

		@Schema(description = "来源：ORDER/REFUND/EXCHANGE/SYSTEM/MANUAL/COMPENSATION", example = "MANUAL", defaultValue = "MANUAL")
		private String source = "MANUAL";

		@Schema(description = "幂等业务单号；为空时按 时间戳 生成", example = "ORDER20261209001")
		private String refNo;

		@Schema(description = "消费金额基数（消费获积时用于 金额×倍率 计算）", example = "128.00")
		private BigDecimal amountBase;

		@Schema(description = "备注", example = "老会员关怀补赠")
		private String remark;

	}

	@Data
	@Schema(description = "积分流水视图")
	public static class PointsRecordVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "流水ID", example = "1001")
		private Long id;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "变动类型：1-消费获积 2-退款扣回 3-积分兑换 4-过期清零 5-人工调整 6-赔付赠送", example = "1")
		private Integer changeType;

		@Schema(description = "变动值", example = "128")
		private Integer pointsChange;

		@Schema(description = "变动前余额", example = "492")
		private Integer beforeBalance;

		@Schema(description = "变动后余额", example = "620")
		private Integer afterBalance;

		@Schema(description = "来源", example = "ORDER")
		private String source;

		@Schema(description = "业务单号", example = "ORDER20261209001")
		private String refNo;

		@Schema(description = "消费金额基数", example = "128.00")
		private BigDecimal amountBase;

		@Schema(description = "积分过期日", example = "2027-12-09")
		private LocalDate expireDate;

		@Schema(description = "操作员工ID", example = "9")
		private Long operatorEmpId;

		@Schema(description = "备注", example = "老会员关怀补赠")
		private String remark;

		@Schema(description = "发生时间", example = "2026-12-09T11:22:33")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "会员资产快照（供订单/收银侧核价使用）")
	public static class MemberSnapshotVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "会员ID", example = "1")
		private Long id;

		@Schema(description = "会员号", example = "M13800138")
		private String memberNo;

		@Schema(description = "手机号（脱敏）", example = "138****8000")
		private String phone;

		@Schema(description = "等级编码", example = "GOLD")
		private String levelCode;

		@Schema(description = "会员折扣率", example = "0.9000")
		private BigDecimal discountRate;

		@Schema(description = "积分倍率", example = "1.20")
		private BigDecimal pointsRate;

		@Schema(description = "可用积分", example = "620")
		private Integer pointsBalance;

		@Schema(description = "信用分", example = "80")
		private Integer creditScore;

		@Schema(description = "状态：0-冻结 1-正常 2-已注销", example = "1")
		private Integer status;

	}

	@Data
	@Schema(description = "会员等级配置视图")
	public static class MemberLevelVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "等级编码", example = "GOLD")
		private String levelCode;

		@Schema(description = "等级名称", example = "黄金会员")
		private String levelName;

		@Schema(description = "折扣率", example = "0.9000")
		private BigDecimal discountRate;

		@Schema(description = "升级成长值门槛", example = "800")
		private Integer thresholdGrowth;

		@Schema(description = "积分倍率", example = "1.20")
		private BigDecimal pointsRate;

		@Schema(description = "免运费门槛", example = "88.00")
		private BigDecimal freeFreightThreshold;

		@Schema(description = "状态：0-停用 1-启用", example = "1")
		private Integer status;

	}

}
