package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.employee.dto.PermissionVO;
import com.fci.employee.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 权限点接口（design.md §2.2 C-REST@1 #18）
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/permissions")
@Tag(name = "权限点管理")
public class PermissionController {

	private final PermissionService permissionService;

	@GetMapping("/tree")
	@PreAuthorize("hasAuthority('perm:list')")
	@Operation(summary = "权限点树")
	public ApiResult<List<PermissionVO>> tree() {
		return ApiResult.ok(permissionService.treePermissions());
	}

}