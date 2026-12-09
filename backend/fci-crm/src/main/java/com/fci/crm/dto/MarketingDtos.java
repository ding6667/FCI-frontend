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
 * 营销域出入参容器：标签体系 / 触达任务 / 回执。
 */
public final class MarketingDtos {

	private MarketingDtos() {
	}

	@Data
	@Schema(description = "标签创建入参")
	public static class TagCreateCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "标签编码（唯一）", example = "RFM_HIGH_VALUE", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "标签编码不能为空")
		private String tagCode;

		@Schema(description = "标签名称", example = "高价值客户", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "标签名称不能为空")
		private String tagName;

		@Schema(description = "标签类型：RFM/统计/行为/手动", example = "RFM", defaultValue = "RFM")
		private String tagType = "RFM";

		@Schema(description = "计算规则 JSON（TODO：依赖订单域数据）", example = "{\"rDays\":30,\"fMin\":3,\"mMin\":500}")
		private String calcRuleJson;

		@Schema(description = "刷新频率：DAILY/WEEKLY/MONTHLY", example = "DAILY", defaultValue = "DAILY")
		private String refreshFreq = "DAILY";

		@Schema(description = "数据来源：ORDER/MEMBER/MANUAL", example = "ORDER", defaultValue = "ORDER")
		private String source = "ORDER";

		@Schema(description = "状态：0-停用 1-启用", example = "1", defaultValue = "1")
		private Integer status = 1;

	}

	@Data
	@Schema(description = "标签视图")
	public static class TagVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "标签ID", example = "1")
		private Long id;

		@Schema(description = "标签编码", example = "RFM_HIGH_VALUE")
		private String tagCode;

		@Schema(description = "标签名称", example = "高价值客户")
		private String tagName;

		@Schema(description = "标签类型", example = "RFM")
		private String tagType;

		@Schema(description = "计算规则 JSON", example = "{\"rDays\":30}")
		private String calcRuleJson;

		@Schema(description = "刷新频率", example = "DAILY")
		private String refreshFreq;

		@Schema(description = "数据来源", example = "ORDER")
		private String source;

		@Schema(description = "状态：0-停用 1-启用", example = "1")
		private Integer status;

		@Schema(description = "创建时间", example = "2026-12-01T09:00:00")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "会员打标签入参")
	public static class TagAssignCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "标签ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "标签ID不能为空")
		private Long tagId;

		@Schema(description = "会员ID列表", example = "[1,2,3]", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "会员不能为空")
		private List<Long> memberIds;

		@Schema(description = "标签值", example = "HIGH")
		private String tagValue;

		@Schema(description = "标签得分", example = "88.50")
		private BigDecimal score;

		@Schema(description = "数据来源：MANUAL/RFM/ORDER", example = "MANUAL", defaultValue = "MANUAL")
		private String source = "MANUAL";

	}

	@Data
	@Schema(description = "受众预览入参")
	public static class CrowdPreviewCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "圈选方式：TAG-按标签 CUSTOM-指定会员", example = "TAG", defaultValue = "TAG")
		private String crowdType = "TAG";

		@Schema(description = "标签ID（crowdType=TAG）", example = "1")
		private Long tagId;

		@Schema(description = "人群明细 JSON（crowdType=CUSTOM，形如 {\"memberIds\":[1,2]}）", example = "{\"memberIds\":[1,2,3]}")
		private String crowdJson;

	}

	@Data
	@Schema(description = "触达任务创建入参")
	public static class OutreachTaskCreateCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "任务名称", example = "双十二高价值会员回馈", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "任务名称不能为空")
		private String taskName;

		@Schema(description = "圈选方式：TAG/CUSTOM", example = "TAG", defaultValue = "TAG")
		private String crowdType = "TAG";

		@Schema(description = "标签ID（crowdType=TAG）", example = "1")
		private Long tagId;

		@Schema(description = "人群明细 JSON（crowdType=CUSTOM）", example = "{\"memberIds\":[1,2,3]}")
		private String crowdJson;

		@Schema(description = "触达渠道：SMS/APP_PUSH/WECHAT", example = "SMS", defaultValue = "SMS")
		private String channel = "SMS";

		@Schema(description = "随发券模板ID（可空）", example = "1")
		private Long couponId;

		@Schema(description = "消息模板内容，支持 {nickname} 变量", example = "尊敬的{nickname}，您有一张满99减15券待领取")
		private String templateContent;

		@Schema(description = "计划执行时间", example = "2026-12-12T09:00:00")
		private LocalDateTime planTime;

		@Schema(description = "预算金额（超限走审批，TODO 对接员工域审批中心）", example = "500.00")
		private BigDecimal budgetAmount;

	}

	@Data
	@Schema(description = "触达任务分页查询条件")
	public static class OutreachTaskQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "任务名称（模糊）", example = "双十二")
		private String taskName;

		@Schema(description = "渠道：SMS/APP_PUSH/WECHAT", example = "SMS")
		private String channel;

		@Schema(description = "状态：0-待执行 1-执行中 2-已完成 3-已终止", example = "0")
		private Integer status;

	}

	@Data
	@Schema(description = "触达任务视图")
	public static class OutreachTaskVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "任务ID", example = "1")
		private Long id;

		@Schema(description = "任务号", example = "OT20261209001")
		private String taskNo;

		@Schema(description = "任务名称", example = "双十二高价值会员回馈")
		private String taskName;

		@Schema(description = "圈选方式", example = "TAG")
		private String crowdType;

		@Schema(description = "标签ID", example = "1")
		private Long tagId;

		@Schema(description = "目标人数", example = "320")
		private Integer memberCount;

		@Schema(description = "渠道", example = "SMS")
		private String channel;

		@Schema(description = "随发券模板ID", example = "1")
		private Long couponId;

		@Schema(description = "消息模板", example = "尊敬的{nickname}，您有一张满99减15券待领取")
		private String templateContent;

		@Schema(description = "计划执行时间", example = "2026-12-12T09:00:00")
		private LocalDateTime planTime;

		@Schema(description = "预算金额", example = "500.00")
		private BigDecimal budgetAmount;

		@Schema(description = "状态：0-待执行 1-执行中 2-已完成 3-已终止", example = "0")
		private Integer status;

		@Schema(description = "创建时间", example = "2026-12-09T09:00:00")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "触达回执视图")
	public static class OutreachReceiptVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "回执ID", example = "1")
		private Long id;

		@Schema(description = "任务ID", example = "1")
		private Long taskId;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "发送时间", example = "2026-12-12T09:00:05")
		private LocalDateTime sendTime;

		@Schema(description = "发送状态：0-待发送 1-成功 2-失败 3-退订", example = "1")
		private Integer sendStatus;

		@Schema(description = "失败原因", example = "短信通道限流")
		private String failReason;

		@Schema(description = "到达时间", example = "2026-12-12T09:00:06")
		private LocalDateTime arriveTime;

		@Schema(description = "点击时间", example = "2026-12-12T09:12:00")
		private LocalDateTime clickTime;

		@Schema(description = "是否领券：0-否 1-是", example = "1")
		private Integer couponReceivedFlag;

		@Schema(description = "转化订单号", example = "ORDER20261212001")
		private String convertOrderNo;

		@Schema(description = "转化金额", example = "128.00")
		private BigDecimal convertAmount;

		@Schema(description = "触达成本", example = "0.05")
		private BigDecimal cost;

	}

	@Data
	@Schema(description = "触达任务效果统计")
	public static class OutreachStatsVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "任务ID", example = "1")
		private Long taskId;

		@Schema(description = "目标人数", example = "320")
		private long total;

		@Schema(description = "发送成功数", example = "300")
		private long sent;

		@Schema(description = "发送失败数", example = "20")
		private long failed;

		@Schema(description = "到达数", example = "290")
		private long arrived;

		@Schema(description = "点击数", example = "85")
		private long clicked;

		@Schema(description = "转化单数", example = "36")
		private long converted;

		@Schema(description = "转化金额合计", example = "4321.50")
		private BigDecimal convertAmount;

		@Schema(description = "触达成本合计", example = "16.00")
		private BigDecimal cost;

	}

	@Data
	@Schema(description = "回执上报入参（通道回执回传）")
	public static class ReceiptReportCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "任务ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "任务ID不能为空")
		private Long taskId;

		@Schema(description = "会员ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "会员ID不能为空")
		private Long memberId;

		@Schema(description = "发送状态：1-成功 2-失败 3-退订", example = "1", defaultValue = "1")
		private Integer sendStatus = 1;

		@Schema(description = "失败原因", example = "短信通道限流")
		private String failReason;

		@Schema(description = "渠道成本", example = "0.05")
		private BigDecimal cost;

		@Schema(description = "转化订单号（用户下单后回传）", example = "ORDER20261212001")
		private String convertOrderNo;

		@Schema(description = "转化金额", example = "128.00")
		private BigDecimal convertAmount;

	}

}
