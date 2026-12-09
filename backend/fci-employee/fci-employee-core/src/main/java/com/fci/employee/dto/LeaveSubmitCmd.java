package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 请假申请入参（hr-phase2-design.md §4.4）：employeeId 为空表示本人申请。
 *
 * @author fci
 */
@Data
@Schema(description = "请假申请入参")
public class LeaveSubmitCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "员工ID，为空表示本人申请（代他人申请需 hr:leave）", example = "1")
	private Long employeeId;

	@NotBlank(message = "请假类型必填")
	@Schema(description = "请假类型：ANNUAL/SICK/PERSONAL/MARRIAGE/FUNERAL/MATERNITY/COMPENSATORY",
			example = "ANNUAL")
	private String leaveType;

	@NotNull(message = "开始时间必填")
	@Schema(description = "请假开始时间 yyyy-MM-ddTHH:mm:ss", example = "2026-11-20T08:00:00")
	private LocalDateTime startTime;

	@NotNull(message = "结束时间必填")
	@Schema(description = "请假结束时间 yyyy-MM-ddTHH:mm:ss", example = "2026-11-20T16:00:00")
	private LocalDateTime endTime;

	@Schema(description = "请假事由", example = "年假调休")
	private String reason;

	@Schema(description = "附件地址，可空", example = "leave-1001.jpg")
	private String attachment;

}