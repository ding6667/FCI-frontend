package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.InventorySaveCmd;
import com.fci.stk.dto.InventoryVO;
import com.fci.stk.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 库存汇总接口（SKU×门店）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/inventories")
@Tag(name = "库存汇总")
public class InventoryController {

	private final InventoryService inventoryService;

	@PostMapping
	@Operation(summary = "初始化库存汇总")
	public ApiResult<Long> create(@Valid @RequestBody InventorySaveCmd cmd) {
		return ApiResult.ok(inventoryService.create(cmd));
	}

	@GetMapping("/{id}")
	@Operation(summary = "库存汇总详情")
	public ApiResult<InventoryVO> getById(@PathVariable Long id) {
		return ApiResult.ok(inventoryService.getById(id));
	}

	@GetMapping
	@Operation(summary = "按门店查询库存汇总列表")
	public ApiResult<List<InventoryVO>> list(@RequestParam Long storeId) {
		return ApiResult.ok(inventoryService.listByStore(storeId));
	}

	@GetMapping("/detail")
	@Operation(summary = "按SKU与门店查询库存汇总")
	public ApiResult<InventoryVO> detail(@RequestParam Long skuId, @RequestParam Long storeId) {
		return ApiResult.ok(inventoryService.getBySkuAndStore(skuId, storeId));
	}

}