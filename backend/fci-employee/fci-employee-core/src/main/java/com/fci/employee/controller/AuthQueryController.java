package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.dto.LoginResult;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 登录态相关查询接口（design.md §8 /auth/me 与 /employees/{empId}:permissions）
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "登录态查询")
public class AuthQueryController {

	private static final String PERM_EMPLOYEE_LIST = "employee:list";

	private final EmployeeService employeeService;

	@GetMapping("/auth/me")
	@Operation(summary = "当前登录人")
	public ApiResult<LoginResult> me() {
		Long empId = OperatorContext.currentEmpId();
		if (empId == null) {
			throw new BizException(ErrorCode.COMMON_401, "登录态缺失");
		}
		return ApiResult.ok(employeeService.getLoginResult(empId));
	}

	@GetMapping("/employees/{empId}:permissions")
	@Operation(summary = "员工权限码集合")
	public ApiResult<List<String>> permissions(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId) {
		Long currentEmpId = OperatorContext.currentEmpId();
		boolean self = currentEmpId != null && empId.equals(currentEmpId);
		if (!self && !OperatorContext.hasPermission(PERM_EMPLOYEE_LIST)) {
			throw new BizException(ErrorCode.EMP_403, "无权限");
		}
		return ApiResult.ok(employeeService.getLoginResult(empId).getPermissions());
	}

}