package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 角色新增 / 变更入参
 *
 * @author fci
 */
@Data
@Schema(description = "角色新增与变更入参")
public class RoleSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotBlank(message = "角色编码不能为空")
	@Schema(description = "角色编码", example = "STORE_MANAGER")
	private String roleCode;

	@NotBlank(message = "角色名称不能为空")
	@Schema(description = "角色名称", example = "店长")
	private String roleName;

	@Schema(description = "数据范围：ALL/REGION/STORE/SELF", example = "STORE")
	private String dataScope;

	@Schema(description = "备注", example = "门店角色示例")
	private String remark;

	@Schema(description = "状态：0-停用 1-启用", example = "1")
	private Integer status;

}