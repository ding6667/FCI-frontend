package com.fci.employee.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 请假单视图（hr-phase2-design.md §4.4）。
 *
 * <p>
 * status：0-待审 1-通过 2-驳回 3-撤销。
 * </p>
 *
 * @author fci
 */
@Data
public class LeaveVO {

	private Long id;

	private Long employeeId;

	private String empName;

	private String leaveType;

	private LocalDateTime startTime;

	private LocalDateTime endTime;

	private BigDecimal durationHours;

	private String reason;

	private String attachment;

	private String approvalNo;

	private Integer status;

	private LocalDateTime createTime;

}