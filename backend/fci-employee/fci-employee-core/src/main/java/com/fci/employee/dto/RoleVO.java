package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 角色视图
 *
 * @author fci
 */
@Data
@Schema(description = "角色视图")
public class RoleVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "角色ID")
	private Long id;

	@Schema(description = "角色编码")
	private String roleCode;

	@Schema(description = "角色名称")
	private String roleName;

	@Schema(description = "数据范围：ALL/REGION/STORE/SELF")
	private String dataScope;

	@Schema(description = "备注")
	private String remark;

	@Schema(description = "状态：0-停用 1-启用")
	private Integer status;

	@Schema(description = "是否内置角色：0-否 1-是")
	private Integer isBuiltin;

	@Schema(description = "已授权权限点ID列表")
	private List<Long> permIds;

}