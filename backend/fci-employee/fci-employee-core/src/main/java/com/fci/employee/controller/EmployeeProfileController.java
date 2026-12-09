package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.employee.dto.EmployeeProfileSaveCmd;
import com.fci.employee.dto.EmployeeProfileVO;
import com.fci.employee.service.EmployeeProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 员工档案扩展接口（hr-phase2-design.md §4.6）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/employees")
@Tag(name = "员工档案扩展")
public class EmployeeProfileController {

	private final EmployeeProfileService employeeProfileService;

	@GetMapping("/{empId}/profile")
	@PreAuthorize("hasAuthority('employee:edit') or #empId == T(com.fci.employee.security.OperatorContext).currentEmpId()")
	@Operation(summary = "员工档案扩展查询（本人可读）")
	public ApiResult<EmployeeProfileVO> getProfile(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId) {
		return ApiResult.ok(employeeProfileService.getProfile(empId));
	}

	@PutMapping("/{empId}/profile")
	@PreAuthorize("hasAuthority('employee:edit')")
	@Operation(summary = "员工档案扩展更新")
	public ApiResult<Void> updateProfile(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId,
			@Valid @RequestBody EmployeeProfileSaveCmd cmd) {
		employeeProfileService.updateProfile(empId, cmd);
		return ApiResult.ok();
	}

}