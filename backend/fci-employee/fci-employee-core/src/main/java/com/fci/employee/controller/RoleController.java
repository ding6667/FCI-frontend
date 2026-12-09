package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.dto.PageData;
import com.fci.employee.dto.RoleSaveCmd;
import com.fci.employee.dto.RoleVO;
import com.fci.employee.service.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色与角色授权接口（design.md §2.2 C-REST@1 #13～#17）
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/roles")
@Tag(name = "角色管理")
public class RoleController {

	private final RoleService roleService;

	@GetMapping("/page")
	@PreAuthorize("hasAuthority('role:list')")
	@Operation(summary = "角色分页查询")
	public ApiResult<PageData<RoleVO>> page(
			@Parameter(description = "当前页码", example = "1") @RequestParam(defaultValue = "1") long current,
			@Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") long size,
			@Parameter(description = "角色名称（模糊）", example = "店长") @RequestParam(required = false) String roleName,
			@Parameter(description = "角色编码（模糊）", example = "STORE_MANAGER") @RequestParam(required = false) String roleCode) {
		return ApiResult.ok(roleService.pageRoles(current, size, roleName, roleCode));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('role:add')")
	@Operation(summary = "新增角色")
	public ApiResult<Long> save(@Valid @RequestBody RoleSaveCmd cmd) {
		return ApiResult.ok(roleService.saveRole(cmd, operatorEmpId()));
	}

	@PutMapping("/{roleId}")
	@PreAuthorize("hasAuthority('role:edit')")
	@Operation(summary = "变更角色")
	public ApiResult<Void> update(
			@Parameter(description = "角色ID", example = "2") @PathVariable Long roleId,
			@Valid @RequestBody RoleSaveCmd cmd) {
		roleService.updateRole(roleId, cmd, operatorEmpId());
		return ApiResult.ok();
	}

	@DeleteMapping("/{roleId}")
	@PreAuthorize("hasAuthority('role:del')")
	@Operation(summary = "删除角色")
	public ApiResult<Void> delete(
			@Parameter(description = "角色ID", example = "2") @PathVariable Long roleId) {
		roleService.deleteRole(roleId, operatorEmpId());
		return ApiResult.ok();
	}

	@PutMapping("/{roleId}/permissions")
	@PreAuthorize("hasAuthority('role:grant')")
	@Operation(summary = "角色授权（全量替换）")
	public ApiResult<Void> assignPermissions(
			@Parameter(description = "角色ID", example = "2") @PathVariable Long roleId,
			@RequestBody PermIdsCmd cmd) {
		roleService.assignPermissions(roleId, cmd.getPermIds(), operatorEmpId());
		return ApiResult.ok();
	}

	private Long operatorEmpId() {
		return OperatorContext.currentEmpId();
	}

	/**
	 * 角色授权入参
	 */
	@Data
	public static class PermIdsCmd {

		@Schema(description = "权限点ID列表（全量替换）", example = "[1,2,3]")
		private List<Long> permIds;

	}

}