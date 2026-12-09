package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.omp.dto.MappingResult;
import com.fci.omp.dto.PriceDiffVO;
import com.fci.omp.service.PlatformMappingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 平台商品映射接口（权威契约 C-AUTH-DESIGN@1）。
 *
 * <p>
 * REST 路径逐字：{@code POST /platform-sku-mappings}、{@code POST /platform-orders:resolve}，
 * 另提供价差巡检 {@code GET /platform-sku-mappings:price-diff}。
 * </p>
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "平台商品映射")
@PreAuthorize("hasAuthority('omp:mapping')")
public class PlatformSkuMappingController {

	private final PlatformMappingService platformMappingService;

	@PostMapping("/platform-sku-mappings")
	@Operation(summary = "建立平台商品映射")
	public ApiResult<Long> mapSku(
			@Parameter(description = "平台ID", example = "1") @RequestParam("platformId") Long platformId,
			@Parameter(description = "平台侧商品/SKU标识", example = "MT-SKU-001") @RequestParam("platformSkuId")
			String platformSkuId,
			@Parameter(description = "本地SKU ID", example = "1") @RequestParam("skuId") Long skuId) {
		return ApiResult.ok(platformMappingService.mapSku(platformId, platformSkuId, skuId));
	}

	@PostMapping("/platform-orders:resolve")
	@Operation(summary = "解析平台订单行的本地映射与价差")
	public ApiResult<MappingResult> resolve(
			@Parameter(description = "平台ID", example = "1") @RequestParam("platformId") Long platformId,
			@Parameter(description = "平台侧商品/SKU标识", example = "MT-SKU-001") @RequestParam("platformSkuId")
			String platformSkuId,
			@Parameter(description = "本地门店ID", example = "1") @RequestParam("storeId") Long storeId,
			@Parameter(description = "平台订单价", example = "9.90")
			@RequestParam(value = "platformPrice", required = false) BigDecimal platformPrice) {
		return ApiResult.ok(platformMappingService.resolve(platformId, platformSkuId, storeId, platformPrice));
	}

	@GetMapping("/platform-sku-mappings:price-diff")
	@Operation(summary = "巡检平台商品价差")
	public ApiResult<List<PriceDiffVO>> patrolPriceDiff(
			@Parameter(description = "平台ID", example = "1")
			@RequestParam(value = "platformId", required = false) Long platformId,
			@Parameter(description = "本地门店ID", example = "1")
			@RequestParam(value = "storeId", required = false) Long storeId) {
		return ApiResult.ok(platformMappingService.patrolPriceDiff(platformId, storeId));
	}

}