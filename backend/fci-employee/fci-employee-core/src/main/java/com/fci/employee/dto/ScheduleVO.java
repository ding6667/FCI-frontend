package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 排班视图（hr-phase2-design.md §4.2）
 *
 * @author fci
 */
@Data
@Schema(description = "排班视图")
public class ScheduleVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	private Long id;

	private Long storeId;

	private Long employeeId;

	private String empName;

	private LocalDate workDate;

	private Long shiftId;

	private String shiftCode;

	private String shiftName;

	private LocalTime startTime;

	private LocalTime endTime;

	@Schema(description = "0草稿 1发布 2锁定")
	private Integer status;

	private String remark;

	private LocalDateTime publishedTime;

	private LocalDateTime createTime;

}