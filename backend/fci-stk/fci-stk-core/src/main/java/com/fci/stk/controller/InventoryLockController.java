package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.InventoryLockSaveCmd;
import com.fci.stk.dto.InventoryLockVO;
import com.fci.stk.service.InventoryLockService;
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
 * 库存锁定接口（BR-11/BR-16）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/inventory-locks")
@Tag(name = "库存锁定")
public class InventoryLockController {

	private final InventoryLockService inventoryLockService;

	@PostMapping
	@Operation(summary = "创建库存锁定（同步扣减批次可售量）")
	public ApiResult<Long> create(@Valid @RequestBody InventoryLockSaveCmd cmd) {
		return ApiResult.ok(inventoryLockService.create(cmd));
	}

	@GetMapping("/{id}")
	@Operation(summary = "锁定记录详情")
	public ApiResult<InventoryLockVO> getById(@PathVariable Long id) {
		return ApiResult.ok(inventoryLockService.getById(id));
	}

	@GetMapping
	@Operation(summary = "按门店与状态查询锁定记录")
	public ApiResult<List<InventoryLockVO>> list(@RequestParam Long storeId,
			@RequestParam(required = false) Byte status) {
		return ApiResult.ok(inventoryLockService.listByStoreAndStatus(storeId, status));
	}

	@GetMapping("/by-batch")
	@Operation(summary = "按批次查询锁定记录")
	public ApiResult<List<InventoryLockVO>> listByBatch(@RequestParam Long batchId) {
		return ApiResult.ok(inventoryLockService.listByBatch(batchId));
	}

}