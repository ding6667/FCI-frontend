package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 补卡入参（hr-phase2-design.md §4.3）：生成 source=2 打卡明细并按补卡重算当日。
 *
 * @author fci
 */
@Data
@Schema(description = "补卡入参")
public class AttendancePatchCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "员工ID必填")
	@Schema(description = "员工ID", example = "1")
	private Long employeeId;

	@NotNull(message = "考勤日期必填")
	@Schema(description = "考勤日期 yyyy-MM-dd，显式传 null 时取打卡时间当日", example = "2026-11-23")
	private LocalDate workDate;

	@NotNull(message = "补卡时间必填")
	@Schema(description = "补卡时间 yyyy-MM-ddTHH:mm:ss", example = "2026-11-23T08:00:00")
	private LocalDateTime punchTime;

	@Schema(description = "补卡原因，仅写入操作审计", example = "设备未识别，人工补卡")
	private String reason;

}