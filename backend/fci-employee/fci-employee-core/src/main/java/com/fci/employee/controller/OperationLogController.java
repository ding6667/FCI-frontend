package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.employee.dto.OperationLogQuery;
import com.fci.employee.dto.OperationLogVO;
import com.fci.employee.dto.PageData;
import com.fci.employee.service.OperationLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作审计查询，接口 #23（C-REST@1）。
 *
 * @author employee-system
 */
@RestController
@RequestMapping("/operation-logs")
@RequiredArgsConstructor
@Tag(name = "操作审计")
public class OperationLogController {

	private final OperationLogService operationLogService;

	/**
	 * 审计日志分页查询
	 * @param query 查询条件
	 * @return 分页结果
	 */
	@GetMapping("/page")
	@PreAuthorize("hasAuthority('audit:read')")
	@Operation(summary = "审计日志分页查询", description = "按 module/action/targetType/targetId/时间范围过滤")
	public ApiResult<PageData<OperationLogVO>> page(
			@Parameter(description = "审计日志查询条件：module=SYS、action=APPROVAL_SUBMIT、targetType=APPROVAL、targetId=90001、startTime=2026-11-20、endTime=2026-11-27、current=1、size=10") OperationLogQuery query) {
		return ApiResult.ok(operationLogService.pageLogs(query));
	}

}