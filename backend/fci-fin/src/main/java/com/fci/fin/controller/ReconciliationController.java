package com.fci.fin.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.fin.dto.ReconDtos.CreditUsedVO;
import com.fci.fin.dto.ReconDtos.MarkDiffCmd;
import com.fci.fin.dto.ReconDtos.MatchResultVO;
import com.fci.fin.dto.ReconDtos.MatchSummaryVO;
import com.fci.fin.dto.ReconDtos.ReconImportCmd;
import com.fci.fin.dto.ReconDtos.ReconQuery;
import com.fci.fin.dto.ReconDtos.ReconVO;
import com.fci.fin.security.OperatorContext;
import com.fci.fin.service.ReconciliationService;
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

/**
 * 渠道对账接口（BR-26/27）。
 */
@RestController
@RequestMapping("/reconciliations")
@RequiredArgsConstructor
@Tag(name = "账务-渠道对账")
public class ReconciliationController {

	private final ReconciliationService reconciliationService;

	@PostMapping("/import")
	@PreAuthorize("hasAuthority('fin:recon:manage')")
	@Operation(summary = "导入平台账单（同日同渠道行级幂等）")
	public ApiResult<Integer> importBill(@Valid @RequestBody ReconImportCmd cmd) {
		return ApiResult.ok(reconciliationService.importPlatformBill(cmd));
	}

	@PostMapping("/{id}/match")
	@PreAuthorize("hasAuthority('fin:recon:manage')")
	@Operation(summary = "单笔匹配（已匹配重复调用幂等）")
	public ApiResult<MatchResultVO> match(@Parameter(description = "对账明细ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(reconciliationService.matchOne(id));
	}

	@PostMapping("/auto-match")
	@PreAuthorize("hasAuthority('fin:recon:manage')")
	@Operation(summary = "批量自动匹配并汇总差异")
	public ApiResult<MatchSummaryVO> autoMatch(
			@Parameter(description = "对账日期", example = "2026-12-08") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reconDate,
			@Parameter(description = "渠道，空表示全部", example = "WECHAT") @RequestParam(required = false) String channel) {
		return ApiResult.ok(reconciliationService.autoMatch(reconDate, channel));
	}

	@PostMapping("/{id}/mark-diff")
	@PreAuthorize("hasAuthority('fin:recon:manage')")
	@Operation(summary = "差异处置（原因必填）")
	public ApiResult<ReconVO> markDiff(@Parameter(description = "对账明细ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody MarkDiffCmd cmd) {
		return ApiResult.ok(reconciliationService.markDiff(id, cmd, OperatorContext.currentEmpId()));
	}

	@GetMapping("/credit-used")
	@PreAuthorize("hasAuthority('fin:recon:view')")
	@Operation(summary = "渠道挂账额度（近 7 日未到账累计）")
	public ApiResult<CreditUsedVO> creditUsed(
			@Parameter(description = "渠道", example = "MEITUAN") @RequestParam String channel) {
		return ApiResult.ok(reconciliationService.creditLimitUsed(channel));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('fin:recon:view')")
	@Operation(summary = "对账明细分页")
	public ApiResult<PageResult<ReconVO>> page(ReconQuery query) {
		return ApiResult.ok(reconciliationService.page(query));
	}

}
