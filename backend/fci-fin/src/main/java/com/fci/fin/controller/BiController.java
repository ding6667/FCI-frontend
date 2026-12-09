package com.fci.fin.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.fin.dto.BiDtos.DailySalesRow;
import com.fci.fin.dto.BiDtos.DashboardVO;
import com.fci.fin.dto.BiDtos.MetricQuery;
import com.fci.fin.dto.BiDtos.MetricVO;
import com.fci.fin.dto.BiDtos.SalesQuery;
import com.fci.fin.dto.BiDtos.WastageQuery;
import com.fci.fin.dto.BiDtos.WastageRow;
import com.fci.fin.service.BiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * BI 指标与经营报表接口（REQ-BI-001～007）。
 */
@RestController
@RequestMapping("/bi")
@RequiredArgsConstructor
@Tag(name = "经营分析-BI 报表")
public class BiController {

	private final BiService biService;

	@GetMapping("/metrics")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "指标字典分页")
	public ApiResult<PageResult<MetricVO>> metrics(MetricQuery query) {
		return ApiResult.ok(biService.pageMetrics(query));
	}

	@GetMapping("/metrics/active")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "启用指标清单")
	public ApiResult<List<MetricVO>> activeMetrics(
			@Parameter(description = "指标类别：SALES/STOCK/WASTE/STOCKOUT/MEMBER/PROFIT", example = "SALES")
			@RequestParam(required = false) String metricType) {
		return ApiResult.ok(biService.listMetrics(metricType));
	}

	@GetMapping("/sales")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "日销售汇总（按日聚合）")
	public ApiResult<List<DailySalesRow>> sales(SalesQuery query) {
		return ApiResult.ok(biService.salesSummary(query));
	}

	@GetMapping("/wastage")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "批次损耗排行")
	public ApiResult<List<WastageRow>> wastage(WastageQuery query) {
		return ApiResult.ok(biService.wastage(query));
	}

	@GetMapping("/dashboard")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "经营看板（销售额/毛利/损耗/临期/热销）")
	public ApiResult<DashboardVO> dashboard(
			@Parameter(description = "统计日期，空取最近有数据日", example = "2026-12-08")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate statDate,
			@Parameter(description = "门店ID，空为全部", example = "1001") @RequestParam(required = false) Long storeId) {
		return ApiResult.ok(biService.dashboard(statDate, storeId));
	}

}
