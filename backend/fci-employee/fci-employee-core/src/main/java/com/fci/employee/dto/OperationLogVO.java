package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审计日志视图，字段与 t_operation_log 同名（camelCase），语义见 C-REST@1。
 *
 * @author employee-system
 */
@Data
@Schema(description = "操作审计日志")
public class OperationLogVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "日志ID")
	private Long id;

	@Schema(description = "操作人员工ID")
	private Long operatorEmpId;

	@Schema(description = "操作人类型：1-员工 2-顾客 3-系统任务 4-平台回调")
	private Integer operatorType;

	@Schema(description = "模块")
	private String module;

	@Schema(description = "动作")
	private String action;

	@Schema(description = "目标对象类型")
	private String targetType;

	@Schema(description = "目标对象ID")
	private Long targetId;

	@Schema(description = "变更前快照 JSON")
	private String beforeJson;

	@Schema(description = "变更后快照 JSON")
	private String afterJson;

	@Schema(description = "客户端IP")
	private String clientIp;

	@Schema(description = "记录时间")
	private LocalDateTime createTime;

}