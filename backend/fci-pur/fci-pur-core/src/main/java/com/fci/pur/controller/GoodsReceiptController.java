package com.fci.pur.controller;

import com.fci.common.api.ApiResult;
import com.fci.pur.dto.GoodsReceiptVO;
import com.fci.pur.dto.ReceiptCmd;
import com.fci.pur.service.GoodsReceiptService;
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

/**
 * 到货验收接口（REQ-SCM-005、UC-PUR-005）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/goods-receipts")
@Tag(name = "到货验收")
public class GoodsReceiptController {

	private final GoodsReceiptService goodsReceiptService;

	@PostMapping("/receive")
	@Operation(summary = "提交验收（BR-09 索证 → BR-08 定级 → 生成 STK 批次 → 回写采购单）")
	public ApiResult<GoodsReceiptVO> receiveGoods(@Valid @RequestBody ReceiptCmd cmd) {
		return ApiResult.ok(goodsReceiptService.receiveGoods(cmd));
	}

	@GetMapping("/{receiptNo}")
	@Operation(summary = "验收单详情（含定级明细与批次回执）")
	public ApiResult<GoodsReceiptVO> getByReceiptNo(
			@Parameter(description = "验收单号", example = "GR20261209001") @PathVariable String receiptNo) {
		return ApiResult.ok(goodsReceiptService.getByReceiptNo(receiptNo));
	}

	@GetMapping
	@Operation(summary = "分页查询验收单")
	public ApiResult<Page<GoodsReceiptVO>> list(
			@Parameter(description = "状态：0-待验收 1-合格入库 2-部分拒收 3-整批拒收", example = "1")
			@RequestParam(required = false) Byte status,
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "采购单ID", example = "1") @RequestParam(required = false) Long poId,
			@Parameter(description = "页码，从 0 开始", example = "0") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "每页条数", example = "20") @RequestParam(defaultValue = "20") int size) {
		return ApiResult.ok(goodsReceiptService.list(status, storeId, poId, page, size));
	}

}