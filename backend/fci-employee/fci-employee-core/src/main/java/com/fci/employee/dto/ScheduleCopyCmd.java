package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 排班周复制入参（hr-phase2-design.md §4.2）
 *
 * @author fci
 */
@Data
@Schema(description = "排班周复制入参")
public class ScheduleCopyCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "门店不能为空")
	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@NotNull(message = "源周起始日不能为空")
	@Schema(description = "源周起始日（周一） yyyy-MM-dd", example = "2026-11-23")
	private LocalDate fromWeekStart;

	@NotNull(message = "目标周起始日不能为空")
	@Schema(description = "目标周起始日（周一） yyyy-MM-dd", example = "2026-11-30")
	private LocalDate toWeekStart;

}