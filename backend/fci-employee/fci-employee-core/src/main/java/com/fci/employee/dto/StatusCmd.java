package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 员工状态变更入参
 *
 * @author fci
 */
@Data
@Schema(description = "员工状态变更入参")
public class StatusCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "状态不能为空")
	@Schema(description = "目标状态：1-在职 2-冻结", example = "1")
	private Integer status;

}