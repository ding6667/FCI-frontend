package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalTime;

/**
 * 班次保存入参（hr-phase2-design.md §4.1）
 *
 * @author fci
 */
@Data
@Schema(description = "班次保存入参")
public class ShiftSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "门店不能为空")
	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@NotBlank(message = "班次编码不能为空")
	@Schema(description = "班次编码，门店内唯一", example = "EARLY")
	private String shiftCode;

	@NotBlank(message = "班次名称不能为空")
	@Schema(description = "班次名称", example = "早班")
	private String shiftName;

	@NotNull(message = "开始时间不能为空")
	@Schema(description = "开始时间 HH:mm:ss", example = "08:00:00")
	private LocalTime startTime;

	@NotNull(message = "结束时间不能为空")
	@Schema(description = "结束时间 HH:mm:ss", example = "16:00:00")
	private LocalTime endTime;

	@Schema(description = "休息时长（分钟）", example = "60")
	private Integer breakMinutes;

	@Schema(description = "是否跨天：0否 1是", example = "0")
	private Integer crossDay;

	@Schema(description = "备注", example = "门店早班")
	private String remark;

}