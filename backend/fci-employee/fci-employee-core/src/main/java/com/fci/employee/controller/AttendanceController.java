package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.employee.dto.AttendanceFixCmd;
import com.fci.employee.dto.AttendanceImportItem;
import com.fci.employee.dto.AttendanceImportResult;
import com.fci.employee.dto.AttendancePatchCmd;
import com.fci.employee.dto.AttendanceSummaryVO;
import com.fci.employee.dto.AttendanceVO;
import com.fci.employee.service.AttendanceService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 考勤与补卡接口（hr-phase2-design.md §4.3）
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "考勤管理")
public class AttendanceController {

	private final AttendanceService attendanceService;

	@PostMapping("/attendance:import")
	@PreAuthorize("hasAuthority('hr:attendance')")
	@Operation(summary = "打卡导入")
	public ApiResult<AttendanceImportResult> importPunches(@RequestBody List<AttendanceImportItem> items) {
		return ApiResult.ok(attendanceService.importPunches(items));
	}

	@GetMapping("/attendance/page")
	@PreAuthorize("hasAuthority('hr:attendance')")
	@Operation(summary = "考勤分页查询")
	public ApiResult<PageResult<AttendanceVO>> page(
			@Parameter(description = "门店ID（可选）", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "员工ID", example = "1") @RequestParam(required = false) Long employeeId,
			@Parameter(description = "开始日期 yyyy-MM-dd", example = "2026-11-23") @RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
			@Parameter(description = "结束日期 yyyy-MM-dd", example = "2026-11-27") @RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
			@Parameter(description = "缺勤标记：0-否 1-是（可选）", example = "0")
			@RequestParam(required = false) Integer absentFlag,
			@Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") long current,
			@Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") long size) {
		return ApiResult.ok(
				attendanceService.pageAttendance(storeId, employeeId, startDate, endDate, absentFlag, current, size));
	}

	@GetMapping("/attendance/summary")
	@PreAuthorize("hasAuthority('hr:attendance')")
	@Operation(summary = "考勤区间汇总")
	public ApiResult<AttendanceSummaryVO> summary(
			@Parameter(description = "门店ID（可选）", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "员工ID", example = "1") @RequestParam(required = false) Long employeeId,
			@Parameter(description = "开始日期 yyyy-MM-dd", example = "2026-11-23") @RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
			@Parameter(description = "结束日期 yyyy-MM-dd", example = "2026-11-27") @RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
		return ApiResult.ok(attendanceService.summary(storeId, employeeId, startDate, endDate));
	}

	@PostMapping("/attendance/{id}:fix")
	@PreAuthorize("hasAuthority('hr:attendance')")
	@Operation(summary = "考勤修正")
	public ApiResult<Void> fix(
			@Parameter(description = "考勤记录ID", example = "1") @PathVariable Long id,
			@RequestBody AttendanceFixCmd cmd) {
		attendanceService.fix(id, cmd);
		return ApiResult.ok();
	}

	@PostMapping("/attendance:patch")
	@PreAuthorize("hasAuthority('hr:attendance')")
	@Operation(summary = "补卡")
	public ApiResult<Long> patch(@Valid @RequestBody AttendancePatchCmd cmd) {
		return ApiResult.ok(attendanceService.patch(cmd));
	}

	@GetMapping("/attendance/mine")
	@Operation(summary = "我的考勤")
	public ApiResult<List<AttendanceVO>> mine(
			@Parameter(description = "开始日期 yyyy-MM-dd", example = "2026-11-23") @RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
			@Parameter(description = "结束日期 yyyy-MM-dd", example = "2026-11-27") @RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
		return ApiResult.ok(attendanceService.mine(startDate, endDate));
	}

}