package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.InventoryLogCmd;
import com.fci.stk.dto.InventoryLogVO;
import com.fci.stk.service.InventoryLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 库存变动流水接口（审计与BI数据源）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/inventory-logs")
@Tag(name = "库存变动流水")
public class InventoryLogController {

	private final InventoryLogService inventoryLogService;

	@PostMapping
	@Operation(summary = "记录库存变动流水")
	public ApiResult<Long> create(@Valid @RequestBody InventoryLogCmd cmd) {
		return ApiResult.ok(inventoryLogService.create(cmd));
	}

	@GetMapping
	@Operation(summary = "按门店与变动类型查询流水（按发生时间倒序）")
	public ApiResult<List<InventoryLogVO>> list(@RequestParam Long storeId,
			@RequestParam(required = false) Byte changeType) {
		return ApiResult.ok(inventoryLogService.listByStore(storeId, changeType));
	}

	@GetMapping("/by-sku")
	@Operation(summary = "按SKU查询变动流水")
	public ApiResult<List<InventoryLogVO>> listBySku(@RequestParam Long skuId) {
		return ApiResult.ok(inventoryLogService.listBySku(skuId));
	}

}