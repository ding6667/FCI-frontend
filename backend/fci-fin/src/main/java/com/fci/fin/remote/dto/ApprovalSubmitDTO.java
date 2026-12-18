package com.fci.fin.remote.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 【TODO-跨模块】审批提交最小契约，字段需与员工域 ApprovalSubmitCmd 对齐。
 */
@Data
@Schema(description = "审批提交（员工域提供，TODO）")
public class ApprovalSubmitDTO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "业务类型：COST_ADJUST", example = "COST_ADJUST")
	private String bizType;

	@Schema(description = "业务单号", example = "SC20261209001")
	private String bizNo;

	@Schema(description = "涉及金额/成本变动", example = "1.20")
	private BigDecimal amount;

	@Schema(description = "申请说明", example = "产地涨价，成本上调 19.4%")
	private String reason;

}
