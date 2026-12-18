package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 员工授权入参
 *
 * @author fci
 */
@Data
@Schema(description = "员工授权入参")
public class AssignRolesCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "角色ID列表（全量替换）", example = "[2]")
	private List<Long> roleIds;

}