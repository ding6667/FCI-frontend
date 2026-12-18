package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 单条排班入参（hr-phase2-design.md §4.2）
 *
 * @author fci
 */
@Data
@Schema(description = "单条排班入参")
public class ScheduleItemCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "员工不能为空")
	@Schema(description = "员工ID", example = "1")
	private Long employeeId;

	@NotNull(message = "排班日期不能为空")
	@Schema(description = "排班日期 yyyy-MM-dd", example = "2026-11-23")
	private LocalDate workDate;

	@NotNull(message = "班次不能为空")
	@Schema(description = "班次ID", example = "1")
	private Long shiftId;

}