package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 审计写入指令，语义见 C-LOG@1：由业务 Service 显式构造并提交，不做 AOP 推导。
 *
 * @author employee-system
 */
@Data
@Schema(description = "操作审计写入指令")
public class OperationLogCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "操作人员工ID（顾客/系统动作可为空）")
	private Long operatorEmpId;

	@Schema(description = "操作人类型：1-员工 2-顾客 3-系统任务 4-平台回调")
	private Integer operatorType;

	@Schema(description = "模块，员工域固定 SYS")
	private String module;

	@Schema(description = "动作，如 EMP_CREATE/APPROVAL_DECIDE")
	private String action;

	@Schema(description = "目标对象类型")
	private String targetType;

	@Schema(description = "目标对象ID")
	private Long targetId;

	@Schema(description = "变更前快照 JSON")
	private String beforeJson;

	@Schema(description = "变更后快照 JSON")
	private String afterJson;

	@Schema(description = "客户端IP，为空时由请求上下文解析")
	private String clientIp;

}