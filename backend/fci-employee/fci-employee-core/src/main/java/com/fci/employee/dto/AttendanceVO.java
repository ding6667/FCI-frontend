package com.fci.employee.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 考勤日汇总视图（hr-phase2-design.md §4.3）。
 *
 * @author fci
 */
@Data
public class AttendanceVO {

	private Long id;

	private Long employeeId;

	private String empNo;

	private String empName;

	private Long storeId;

	private LocalDate workDate;

	private Integer shouldMinutes;

	private Integer actualMinutes;

	private Integer lateMinutes;

	private Integer earlyMinutes;

	private Integer absentFlag;

	private Integer overtimeMinutes;

	private Integer lockedFlag;

	private Integer source;

}