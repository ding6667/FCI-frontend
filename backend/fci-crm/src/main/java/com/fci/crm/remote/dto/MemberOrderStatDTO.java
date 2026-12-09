package com.fci.crm.remote.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 【TODO-跨模块】订单域返回的会员消费统计，用于 RFM 标签计算。
 */
@Data
@Schema(description = "会员消费统计（订单域提供，TODO）")
public class MemberOrderStatDTO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "距最近一次消费天数（R）", example = "12")
	private Integer recencyDays;

	@Schema(description = "近 90 天消费频次（F）", example = "7")
	private Integer frequency;

	@Schema(description = "近 90 天消费金额（M）", example = "1280.50")
	private BigDecimal monetary;

}
