package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.employee.dto.ShiftSaveCmd;
import com.fci.employee.dto.ShiftVO;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.service.ShiftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
 * 班次定义接口（hr-phase2-design.md §4.1）
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/shifts")
@Tag(name = "班次管理")
public class ShiftController {

	private final ShiftService shiftService;

	@GetMapping
	@PreAuthorize("hasAuthority('hr:shift')")
	@Operation(summary = "班次列表")
	public ApiResult<List<ShiftVO>> list(
			@Parameter(description = "门店ID（可选）", example = "1") @RequestParam(required = false) Long storeId) {
		return ApiResult.ok(shiftService.list(storeId));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('hr:shift')")
	@Operation(summary = "新建班次")
	public ApiResult<Long> create(@Valid @RequestBody ShiftSaveCmd cmd) {
		return ApiResult.ok(shiftService.create(cmd, OperatorContext.currentEmpId()));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('hr:shift')")
	@Operation(summary = "更新班次")
	public ApiResult<Void> update(
			@Parameter(description = "班次ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody ShiftSaveCmd cmd) {
		shiftService.update(id, cmd, OperatorContext.currentEmpId());
		return ApiResult.ok();
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('hr:shift')")
	@Operation(summary = "删除班次")
	public ApiResult<Void> delete(
			@Parameter(description = "班次ID", example = "1") @PathVariable Long id) {
		shiftService.delete(id, OperatorContext.currentEmpId());
		return ApiResult.ok();
	}

}