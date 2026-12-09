package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 批量排班入参（hr-phase2-design.md §4.2）
 *
 * @author fci
 */
@Data
@Schema(description = "批量排班入参")
public class ScheduleBatchCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "门店不能为空")
	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Valid
	@NotEmpty(message = "排班明细不能为空")
	@Schema(description = "排班明细", example = "[{\"employeeId\":1,\"workDate\":\"2026-11-23\",\"shiftId\":1}]")
	private List<ScheduleItemCmd> items;

}