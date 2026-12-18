package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.omp.dto.PlatformQuery;
import com.fci.omp.dto.PlatformSaveCmd;
import com.fci.omp.dto.PlatformVO;
import com.fci.omp.service.PlatformService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 第三方平台档案接口。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/platforms")
@Tag(name = "平台档案")
@PreAuthorize("hasAuthority('omp:platform')")
public class PlatformController {

	private final PlatformService platformService;

	@GetMapping
	@Operation(summary = "平台档案分页查询")
	public ApiResult<PageResult<PlatformVO>> page(PlatformQuery query) {
		return ApiResult.ok(platformService.page(query));
	}

	@GetMapping("/{id}")
	@Operation(summary = "平台档案详情")
	public ApiResult<PlatformVO> detail(
			@Parameter(description = "平台ID", example = "1") @PathVariable("id") Long id) {
		return ApiResult.ok(platformService.detail(id));
	}

	@PostMapping
	@Operation(summary = "新增平台档案")
	public ApiResult<Long> create(@Valid @RequestBody PlatformSaveCmd cmd) {
		return ApiResult.ok(platformService.create(cmd));
	}

	@PutMapping("/{id}")
	@Operation(summary = "变更平台档案")
	public ApiResult<Void> update(
			@Parameter(description = "平台ID", example = "1") @PathVariable("id") Long id,
			@Valid @RequestBody PlatformSaveCmd cmd) {
		platformService.update(id, cmd);
		return ApiResult.ok();
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "删除平台档案")
	public ApiResult<Void> delete(
			@Parameter(description = "平台ID", example = "1") @PathVariable("id") Long id) {
		platformService.delete(id);
		return ApiResult.ok();
	}

	@PatchMapping("/{id}/sync-status")
	@Operation(summary = "维护平台同步状态")
	public ApiResult<Void> updateSyncStatus(
			@Parameter(description = "平台ID", example = "1") @PathVariable("id") Long id,
			@Parameter(description = "同步状态：0-中断 1-正常 2-降级", example = "1") @RequestParam("syncStatus")
			Integer syncStatus,
			@Parameter(description = "最近同步时间 yyyy-MM-dd HH:mm:ss", example = "2026-12-08 09:00:00")
			@RequestParam(value = "lastSyncTime", required = false)
			@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime lastSyncTime) {
		platformService.updateSyncStatus(id, syncStatus, lastSyncTime);
		return ApiResult.ok();
	}

}