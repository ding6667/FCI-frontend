package com.fci.employee.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 假期余额视图（hr-phase2-design.md §4.4）：可用余额 = 总额 - 已用。
 *
 * @author fci
 */
@Data
public class LeaveBalanceVO {

	private Long id;

	private Long employeeId;

	private String leaveType;

	private Integer year;

	private BigDecimal totalHours;

	private BigDecimal usedHours;

	private BigDecimal availableHours;

}