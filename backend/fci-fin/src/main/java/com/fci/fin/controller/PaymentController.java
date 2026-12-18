package com.fci.fin.controller;

import com.fci.common.api.ApiResult;
import com.fci.fin.dto.PaymentDtos.PayCallbackCmd;
import com.fci.fin.dto.PaymentDtos.PayCreateCmd;
import com.fci.fin.dto.PaymentDtos.PayCreateVO;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.fin.dto.PaymentDtos.RefundCmd;
import com.fci.fin.dto.PaymentDtos.SumQuery;
import com.fci.fin.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 支付与收款接口（契约 PaymentService）。
 */
@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@Tag(name = "账务-支付收款")
public class PaymentController {

	private final PaymentService paymentService;

	@PostMapping
	@PreAuthorize("hasAuthority('fin:payment:manage')")
	@Operation(summary = "发起支付（同订单同渠道同金额幂等）")
	public ApiResult<PayCreateVO> create(@Valid @RequestBody PayCreateCmd cmd) {
		return ApiResult.ok(paymentService.createPayment(cmd));
	}

	@PostMapping("/callback")
	@Operation(summary = "支付平台回调（验签+幂等键）")
	public ApiResult<Boolean> callback(@Valid @RequestBody PayCallbackCmd cmd) {
		return ApiResult.ok(paymentService.handleCallback(cmd));
	}

	@PostMapping("/refund")
	@PreAuthorize("hasAuthority('fin:payment:manage')")
	@Operation(summary = "原路退款（部分/多次，幂等键兜底）")
	public ApiResult<String> refund(@Valid @RequestBody RefundCmd cmd) {
		return ApiResult.ok(paymentService.refund(cmd));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('fin:payment:view')")
	@Operation(summary = "按订单查支付与退款流水")
	public ApiResult<List<PaymentVO>> byOrder(
			@Parameter(description = "订单ID", example = "90001") @RequestParam Long orderId) {
		return ApiResult.ok(paymentService.getByOrder(orderId));
	}

	@GetMapping("/received")
	@PreAuthorize("hasAuthority('fin:payment:view')")
	@Operation(summary = "日结实收合计（已扣退款）")
	public ApiResult<BigDecimal> received(SumQuery query) {
		return ApiResult.ok(paymentService.sumReceived(query));
	}

	@GetMapping("/{payNo}")
	@PreAuthorize("hasAuthority('fin:payment:view')")
	@Operation(summary = "按支付流水号查询")
	public ApiResult<PaymentVO> byPayNo(
			@Parameter(description = "支付流水号", example = "P20261209100001") @PathVariable String payNo) {
		return ApiResult.ok(paymentService.getByPayNo(payNo));
	}

}
