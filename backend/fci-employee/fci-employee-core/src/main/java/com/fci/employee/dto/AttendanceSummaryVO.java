package com.fci.employee.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 考勤区间汇总（hr-phase2-design.md §4.3）：出勤率 = 实出勤 / 应出勤。
 *
 * @author fci
 */
@Data
public class AttendanceSummaryVO {

	private BigDecimal attendanceRate;

	private long totalMinutes;

	private long overtimeMinutes;

	private int lateCount;

	private int absentCount;

}