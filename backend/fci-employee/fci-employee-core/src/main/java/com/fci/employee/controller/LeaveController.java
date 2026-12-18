package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.employee.dto.LeaveBalanceVO;
import com.fci.employee.dto.LeaveSubmitCmd;
import com.fci.employee.dto.LeaveVO;
import com.fci.employee.service.LeaveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 请假与假期余额接口（hr-phase2-design.md §4.4）
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/leaves")
@Tag(name = "请假管理")
public class LeaveController {

	private final LeaveService leaveService;

	@PostMapping
	@Operation(summary = "提交请假（本人登录态即可，代他人申请需 hr:leave）")
	public ApiResult<LeaveVO> submit(@Valid @RequestBody LeaveSubmitCmd cmd) {
		return ApiResult.ok(leaveService.submit(cmd));
	}

	@PostMapping("/{id}:cancel")
	@Operation(summary = "撤销请假单")
	public ApiResult<Void> cancel(
			@Parameter(description = "请假单ID", example = "1001") @PathVariable Long id) {
		leaveService.cancel(id);
		return ApiResult.ok();
	}

	@GetMapping("/page")
	@PreAuthorize("hasAuthority('hr:leave')")
	@Operation(summary = "请假单分页查询")
	public ApiResult<PageResult<LeaveVO>> page(
			@Parameter(description = "员工ID", example = "1") @RequestParam(required = false) Long employeeId,
			@Parameter(description = "门店ID（可选）", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "状态：0-待审 1-通过 2-驳回 3-撤销（可选）", example = "1")
			@RequestParam(required = false) Integer status,
			@Parameter(description = "开始日期 yyyy-MM-dd", example = "2026-11-23") @RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
			@Parameter(description = "结束日期 yyyy-MM-dd", example = "2026-11-27") @RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
			@Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") long current,
			@Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") long size) {
		return ApiResult.ok(
				leaveService.pageLeaves(employeeId, storeId, status, startDate, endDate, current, size));
	}

	@GetMapping("/balance")
	@Operation(summary = "假期余额查询")
	public ApiResult<List<LeaveBalanceVO>> balance(
			@Parameter(description = "员工ID，不传查询本人", example = "1")
			@RequestParam(required = false) Long employeeId,
			@Parameter(description = "年度", example = "2026") @RequestParam(required = false) Integer year) {
		return ApiResult.ok(leaveService.balance(employeeId, year));
	}

}