package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 班次视图（hr-phase2-design.md §4.1）
 *
 * @author fci
 */
@Data
@Schema(description = "班次视图")
public class ShiftVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	private Long id;

	private Long storeId;

	private String shiftCode;

	private String shiftName;

	private LocalTime startTime;

	private LocalTime endTime;

	private Integer breakMinutes;

	private Integer crossDay;

	private Integer status;

	private String remark;

	private LocalDateTime createTime;

	private LocalDateTime updateTime;

}