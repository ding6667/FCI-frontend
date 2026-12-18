package com.fci.pur.controller;

import com.fci.common.api.ApiResult;
import com.fci.pur.dto.PoCreateCmd;
import com.fci.pur.dto.PurchaseOrderVO;
import com.fci.pur.service.PurchaseOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 采购订单接口（REQ-SCM-001/003、UC-PUR-003）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/purchase-orders")
@Tag(name = "采购订单")
public class PurchaseOrderController {

	private final PurchaseOrderService purchaseOrderService;

	@PostMapping
	@Operation(summary = "创建采购订单（BR-09 供应商资质、BR-07 超额审批）")
	public ApiResult<String> create(@Valid @RequestBody PoCreateCmd cmd) {
		return ApiResult.ok(purchaseOrderService.create(cmd));
	}

	@PostMapping("/{poNo}/release")
	@Operation(summary = "下达采购订单")
	public ApiResult<Void> release(
			@Parameter(description = "采购单号", example = "PO20261208001") @PathVariable String poNo) {
		purchaseOrderService.release(poNo);
		return ApiResult.ok();
	}

	@PostMapping("/{poNo}/close")
	@Operation(summary = "关闭采购订单（存在未完结验收时拒绝 PUR_006）")
	public ApiResult<Void> close(
			@Parameter(description = "采购单号", example = "PO20261208001") @PathVariable String poNo,
			@Parameter(description = "关闭原因", example = "供应商断供") @RequestParam String reason) {
		purchaseOrderService.close(poNo, reason);
		return ApiResult.ok();
	}

	@PostMapping("/{poNo}/void")
	@Operation(summary = "作废采购订单（仅草稿/待审批）")
	public ApiResult<Void> voidPo(
			@Parameter(description = "采购单号", example = "PO20261208001") @PathVariable String poNo,
			@Parameter(description = "作废原因", example = "录错了供应商") @RequestParam String reason) {
		purchaseOrderService.voidPo(poNo, reason);
		return ApiResult.ok();
	}

	@GetMapping("/{poNo}")
	@Operation(summary = "采购单详情（含明细）")
	public ApiResult<PurchaseOrderVO> getByPoNo(
			@Parameter(description = "采购单号", example = "PO20261208001") @PathVariable String poNo) {
		return ApiResult.ok(purchaseOrderService.getByPoNo(poNo));
	}

	@GetMapping
	@Operation(summary = "分页查询采购订单")
	public ApiResult<Page<PurchaseOrderVO>> list(
			@Parameter(description = "状态：0-草稿 1-待审批 2-已下达 3-部分到货 4-已完成 5-已关闭 6-已作废", example = "2")
			@RequestParam(required = false) Byte status,
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "供应商ID", example = "1") @RequestParam(required = false) Long supplierId,
			@Parameter(description = "页码，从 0 开始", example = "0") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "每页条数", example = "20") @RequestParam(defaultValue = "20") int size) {
		return ApiResult.ok(purchaseOrderService.list(status, storeId, supplierId, page, size));
	}

	@GetMapping("/replenish-suggestions")
	@Operation(summary = "补货建议（REQ-SCM-001，库存/销量因子接口 TODO 占位，当前返回空）")
	public ApiResult<List<String>> suggestReplenish(
			@Parameter(description = "门店ID", example = "1") @RequestParam Long storeId) {
		return ApiResult.ok(purchaseOrderService.suggestReplenish(storeId));
	}

}