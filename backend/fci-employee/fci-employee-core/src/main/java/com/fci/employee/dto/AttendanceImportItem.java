package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 打卡导入明细（hr-phase2-design.md §4.3）：员工按 empNo 匹配，punchTime 为打卡时间。
 *
 * @author fci
 */
@Data
@Schema(description = "打卡导入明细")
public class AttendanceImportItem implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "员工编号", example = "\"1001\"")
	private String employeeNo;

	@Schema(description = "打卡时间 yyyy-MM-ddTHH:mm:ss", example = "2026-11-23T08:00:00")
	private LocalDateTime punchTime;

	@Schema(description = "设备编号", example = "DEV-S001-01")
	private String deviceId;

}