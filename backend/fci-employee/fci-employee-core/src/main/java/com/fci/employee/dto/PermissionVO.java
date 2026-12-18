package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 权限点视图（树形）
 *
 * @author fci
 */
@Data
@Schema(description = "权限点视图")
public class PermissionVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "权限ID")
	private Long id;

	@Schema(description = "权限编码")
	private String permCode;

	@Schema(description = "权限名称")
	private String permName;

	@Schema(description = "类型：1-菜单 2-按钮 3-接口")
	private Integer permType;

	@Schema(description = "父权限ID，0为根")
	private Long parentId;

	@Schema(description = "受控接口路径")
	private String apiPath;

	@Schema(description = "排序")
	private Integer sortOrder;

	@Schema(description = "子权限")
	private List<PermissionVO> children;

}