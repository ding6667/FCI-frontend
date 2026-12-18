package com.fci.fin.controller;

import com.fci.common.api.ApiResult;
import com.fci.fin.dto.BiDtos.BatchWasteUpsertCmd;
import com.fci.fin.dto.BiDtos.DailySalesUpsertCmd;
import com.fci.fin.dto.CostDtos.SkuCostVO;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.fin.dto.ReconDtos.CreditUsedVO;
import com.fci.fin.service.BiService;
import com.fci.fin.service.PaymentService;
import com.fci.fin.service.ReconciliationService;
import com.fci.fin.service.SkuCostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

/**
 * FIN 内部接口，仅服务间调用；由 fci-security 的 InnerAuthFilter 校验签名与 nonce。
 *
 * <p>对外契约见 {@code com.fci.fin.api.RemoteFinService}。</p>
 */
@RestController
@RequestMapping("/inner/fin")
@RequiredArgsConstructor
@Tag(name = "内部接口-FIN")
public class InnerFinController {

	private final PaymentService paymentService;

	private final SkuCostService skuCostService;

	private final ReconciliationService reconciliationService;

	private final BiService biService;

	@GetMapping("/payments/{payNo}")
	@Operation(summary = "按支付流水号查询（订单域核账）")
	public ApiResult<PaymentVO> payment(
			@Parameter(description = "支付流水号", example = "P20261209100001") @PathVariable String payNo) {
		return ApiResult.ok(paymentService.getByPayNo(payNo));
	}

	@GetMapping("/sku-costs/latest")
	@Operation(summary = "SKU 最新成本（订单域毛利/定价）")
	public ApiResult<SkuCostVO> latestCost(
			@Parameter(description = "SKU ID", example = "20001") @RequestParam Long skuId,
			@Parameter(description = "门店ID，0 为全店口径", example = "0") @RequestParam(defaultValue = "0") Long storeId) {
		return ApiResult.ok(skuCostService.latestCost(skuId, storeId));
	}

	@GetMapping("/reconciliations/credit-used")
	@Operation(summary = "渠道挂账额度（风控联动）")
	public ApiResult<CreditUsedVO> creditUsed(
			@Parameter(description = "渠道", example = "MEITUAN") @RequestParam String channel) {
		return ApiResult.ok(reconciliationService.creditLimitUsed(channel));
	}

	@PostMapping("/reports/daily-sales")
	@Operation(summary = "ETL 推送日销售宽表（幂等 upsert）")
	public ApiResult<Void> upsertDailySales(@RequestBody DailySalesUpsertCmd cmd) {
		biService.upsertDailySales(cmd);
		return ApiResult.ok();
	}

	@PostMapping("/reports/batch-waste")
	@Operation(summary = "ETL 推送批次损耗宽表（幂等 upsert）")
	public ApiResult<Void> upsertBatchWaste(@Valid @RequestBody BatchWasteUpsertCmd cmd) {
		biService.upsertBatchWaste(cmd);
		return ApiResult.ok();
	}

}
