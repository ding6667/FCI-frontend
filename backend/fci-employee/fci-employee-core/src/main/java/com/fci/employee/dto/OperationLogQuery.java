package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 审计日志分页查询条件，时间入参支持 {@code yyyy-MM-dd} 与 {@code yyyy-MM-dd HH:mm:ss}。
 *
 * @author employee-system
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "操作审计日志查询条件")
public class OperationLogQuery extends PageQuery {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "模块", example = "SYS")
	private String module;

	@Schema(description = "动作", example = "APPROVAL_SUBMIT")
	private String action;

	@Schema(description = "目标对象类型", example = "APPROVAL")
	private String targetType;

	@Schema(description = "目标对象ID", example = "90001")
	private Long targetId;

	@Schema(description = "开始时间（含），yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss", example = "2026-11-20")
	private String startTime;

	@Schema(description = "结束时间（含），yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss", example = "2026-11-27")
	private String endTime;

}