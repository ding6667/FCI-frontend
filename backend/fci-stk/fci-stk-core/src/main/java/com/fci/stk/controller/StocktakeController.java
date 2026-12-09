package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.StocktakeSaveCmd;
import com.fci.stk.dto.StocktakeVO;
import com.fci.stk.service.StocktakeService;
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
 * 盘点单接口（单头+明细，BR-07）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/stocktakes")
@Tag(name = "盘点单")
public class StocktakeController {

	private final StocktakeService stocktakeService;

	@PostMapping
	@Operation(summary = "创建盘点单（单头+明细，自动核算差异）")
	public ApiResult<Long> create(@Valid @RequestBody StocktakeSaveCmd cmd) {
		return ApiResult.ok(stocktakeService.create(cmd));
	}

	@GetMapping("/{id}")
	@Operation(summary = "盘点单详情（含明细）")
	public ApiResult<StocktakeVO> getById(@PathVariable Long id) {
		return ApiResult.ok(stocktakeService.getById(id));
	}

	@GetMapping
	@Operation(summary = "按门店查询盘点单列表")
	public ApiResult<List<StocktakeVO>> list(@RequestParam Long storeId) {
		return ApiResult.ok(stocktakeService.listByStore(storeId));
	}

	@GetMapping("/by-status")
	@Operation(summary = "按状态查询盘点单列表")
	public ApiResult<List<StocktakeVO>> listByStatus(@RequestParam Byte status) {
		return ApiResult.ok(stocktakeService.listByStatus(status));
	}

}