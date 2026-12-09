package com.fci.employee.controller;

import com.fci.employee.security.OperatorContext;
import com.fci.common.api.ApiResult;
import com.fci.employee.dto.AssignRolesCmd;
import com.fci.employee.dto.EmployeeQuery;
import com.fci.employee.dto.EmployeeSaveCmd;
import com.fci.employee.dto.EmployeeVO;
import com.fci.employee.dto.PageData;
import com.fci.employee.dto.PasswordResetCmd;
import com.fci.employee.dto.QuotaCmd;
import com.fci.employee.dto.StatusCmd;
import com.fci.employee.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 员工档案与账号管理接口（design.md §2.2 C-REST@1 #4～#12）
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/employees")
@Tag(name = "员工管理")
public class EmployeeController {

	private final EmployeeService employeeService;

	@GetMapping("/page")
	@PreAuthorize("hasAuthority('employee:list')")
	@Operation(summary = "员工分页查询")
	public ApiResult<PageData<EmployeeVO>> page(EmployeeQuery query) {
		return ApiResult.ok(employeeService.pageEmployees(query));
	}

	@GetMapping("/{empId}")
	@PreAuthorize("hasAuthority('employee:list')")
	@Operation(summary = "员工详情")
	public ApiResult<EmployeeVO> get(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId) {
		return ApiResult.ok(employeeService.getEmployee(empId));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('employee:add')")
	@Operation(summary = "员工入职")
	public ApiResult<Long> create(@Valid @RequestBody EmployeeSaveCmd cmd) {
		return ApiResult.ok(employeeService.createEmployee(cmd, operatorEmpId()));
	}

	@PutMapping("/{empId}")
	@PreAuthorize("hasAuthority('employee:edit')")
	@Operation(summary = "员工资料变更")
	public ApiResult<Void> update(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId,
			@Valid @RequestBody EmployeeSaveCmd cmd) {
		employeeService.updateEmployee(empId, cmd, operatorEmpId());
		return ApiResult.ok();
	}

	@PutMapping("/{empId}/password")
	@PreAuthorize("hasAuthority('employee:reset')")
	@Operation(summary = "重置口令")
	public ApiResult<Void> resetPassword(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId,
			@Valid @RequestBody PasswordResetCmd cmd) {
		employeeService.resetPassword(empId, cmd.getNewPassword(), operatorEmpId());
		return ApiResult.ok();
	}

	@PutMapping("/{empId}/status")
	@PreAuthorize("hasAuthority('employee:edit')")
	@Operation(summary = "冻结 / 解冻")
	public ApiResult<Void> changeStatus(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId,
			@Valid @RequestBody StatusCmd cmd) {
		employeeService.changeStatus(empId, cmd.getStatus(), operatorEmpId());
		return ApiResult.ok();
	}

	@PostMapping("/{empId}:disable-on-leave")
	@PreAuthorize("hasAuthority('employee:leave')")
	@Operation(summary = "离职停用")
	public ApiResult<Void> disableOnLeave(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId,
			@RequestBody(required = false) LeaveCmd cmd) {
		employeeService.disableOnLeave(empId, cmd == null ? null : cmd.getLeaveDate());
		return ApiResult.ok();
	}

	@PutMapping("/{empId}/approval-limit")
	@PreAuthorize("hasAuthority('employee:quota')")
	@Operation(summary = "设置授权额度")
	public ApiResult<Void> setApprovalLimit(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId,
			@Valid @RequestBody QuotaCmd cmd) {
		employeeService.setApprovalLimit(empId, cmd.getLimit(), operatorEmpId());
		return ApiResult.ok();
	}

	@PutMapping("/{empId}/roles")
	@PreAuthorize("hasAuthority('employee:grant')")
	@Operation(summary = "员工授权")
	public ApiResult<Void> assignRoles(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId,
			@RequestBody AssignRolesCmd cmd) {
		employeeService.assignRoles(empId, cmd.getRoleIds(), operatorEmpId());
		return ApiResult.ok();
	}

	private Long operatorEmpId() {
		return OperatorContext.currentEmpId();
	}

	/**
	 * 离职停用入参
	 */
	@Data
	public static class LeaveCmd {

		@Schema(description = "离职日期", example = "2026-11-30")
		private LocalDate leaveDate;

	}

}