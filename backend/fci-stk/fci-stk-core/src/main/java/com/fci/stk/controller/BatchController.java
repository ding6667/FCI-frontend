package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.BatchSaveCmd;
import com.fci.stk.dto.BatchVO;
import com.fci.stk.service.BatchService;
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
 * 库存批次接口（效期与追溯主键）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/batches")
@Tag(name = "库存批次")
public class BatchController {

	private final BatchService batchService;

	@PostMapping
	@Operation(summary = "新增入库批次")
	public ApiResult<Long> create(@Valid @RequestBody BatchSaveCmd cmd) {
		return ApiResult.ok(batchService.create(cmd));
	}

	@GetMapping("/{id}")
	@Operation(summary = "批次详情")
	public ApiResult<BatchVO> getById(@PathVariable Long id) {
		return ApiResult.ok(batchService.getById(id));
	}

	@GetMapping
	@Operation(summary = "按门店查询批次台账（按到期日升序）")
	public ApiResult<List<BatchVO>> list(@RequestParam Long storeId,
			@RequestParam(required = false) Long skuId) {
		if (skuId == null) {
			return ApiResult.ok(batchService.listByStore(storeId));
		}
		return ApiResult.ok(batchService.listBySkuAndStore(skuId, storeId));
	}

}