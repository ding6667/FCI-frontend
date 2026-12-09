package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 考勤修正入参（hr-phase2-design.md §4.3）：仅非空字段落库，remark 只进审计。
 *
 * @author fci
 */
@Data
@Schema(description = "考勤修正入参")
public class AttendanceFixCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "应工作时长（分钟），显式传 null 不修改", example = "420")
	private Integer shouldMinutes;

	@Schema(description = "实际工作时长（分钟），显式传 null 不修改", example = "420")
	private Integer actualMinutes;

	@Schema(description = "迟到时长（分钟），显式传 null 不修改", example = "0")
	private Integer lateMinutes;

	@Schema(description = "早退时长（分钟），显式传 null 不修改", example = "0")
	private Integer earlyMinutes;

	@Schema(description = "缺勤标记：0-否 1-是，显式传 null 不修改", example = "0")
	private Integer absentFlag;

	@Schema(description = "加班时长（分钟），显式传 null 不修改", example = "0")
	private Integer overtimeMinutes;

	@Schema(description = "修正说明，仅写入操作审计", example = "正常出勤")
	private String remark;

}