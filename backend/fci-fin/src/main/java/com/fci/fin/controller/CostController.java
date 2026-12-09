package com.fci.fin.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.fin.dto.CostDtos.SkuCostCmd;
import com.fci.fin.dto.CostDtos.SkuCostQuery;
import com.fci.fin.dto.CostDtos.SkuCostVO;
import com.fci.fin.service.SkuCostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * SKU 成本接口（BR-05/BR-14）。
 */
@RestController
@RequestMapping("/sku-costs")
@RequiredArgsConstructor
@Tag(name = "账务-商品成本")
public class CostController {

	private final SkuCostService skuCostService;

	@PostMapping
	@PreAuthorize("hasAuthority('fin:cost:manage')")
	@Operation(summary = "成本登记/调价（涨幅超 20% 需审批 TODO）")
	public ApiResult<SkuCostVO> record(@Valid @RequestBody SkuCostCmd cmd) {
		return ApiResult.ok(skuCostService.recordCost(cmd));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('fin:cost:view')")
	@Operation(summary = "成本变动分页")
	public ApiResult<PageResult<SkuCostVO>> page(SkuCostQuery query) {
		return ApiResult.ok(skuCostService.page(query));
	}

	@GetMapping("/latest")
	@PreAuthorize("hasAuthority('fin:cost:view')")
	@Operation(summary = "SKU 最新成本")
	public ApiResult<SkuCostVO> latest(@Parameter(description = "SKU ID", example = "20001") @RequestParam Long skuId,
			@Parameter(description = "门店ID，0 为全店口径", example = "0") @RequestParam(defaultValue = "0") Long storeId) {
		return ApiResult.ok(skuCostService.latestCost(skuId, storeId));
	}

}
