package com.fci.fin.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.fin.dto.InvoiceDtos.InvoiceApplyCmd;
import com.fci.fin.dto.InvoiceDtos.InvoiceIssueCmd;
import com.fci.fin.dto.InvoiceDtos.InvoiceQuery;
import com.fci.fin.dto.InvoiceDtos.InvoiceRedCmd;
import com.fci.fin.dto.InvoiceDtos.InvoiceVO;
import com.fci.fin.service.InvoiceService;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * 发票接口（申请/开具回填/红冲/作废）。
 */
@RestController
@RequestMapping("/invoices")
@RequiredArgsConstructor
@Tag(name = "账务-发票")
public class InvoiceController {

	private final InvoiceService invoiceService;

	@PostMapping
	@PreAuthorize("hasAuthority('fin:invoice:manage')")
	@Operation(summary = "开票申请（企业抬头校验税号）")
	public ApiResult<InvoiceVO> apply(@Valid @RequestBody InvoiceApplyCmd cmd) {
		return ApiResult.ok(invoiceService.apply(cmd));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('fin:invoice:view')")
	@Operation(summary = "发票分页查询")
	public ApiResult<PageResult<InvoiceVO>> page(InvoiceQuery query) {
		return ApiResult.ok(invoiceService.page(query));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('fin:invoice:view')")
	@Operation(summary = "发票详情")
	public ApiResult<InvoiceVO> detail(@Parameter(description = "发票ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(invoiceService.getById(id));
	}

	@PostMapping("/{id}/issue")
	@PreAuthorize("hasAuthority('fin:invoice:manage')")
	@Operation(summary = "开票结果回填（1-已开具 / 2-失败）")
	public ApiResult<InvoiceVO> issue(@Parameter(description = "发票ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody InvoiceIssueCmd cmd) {
		return ApiResult.ok(invoiceService.issue(id, cmd));
	}

	@PostMapping("/{id}/red-flush")
	@PreAuthorize("hasAuthority('fin:invoice:manage')")
	@Operation(summary = "红冲（仅已开具发票）")
	public ApiResult<InvoiceVO> redFlush(@Parameter(description = "发票ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody InvoiceRedCmd cmd) {
		return ApiResult.ok(invoiceService.redFlush(id, cmd));
	}

	@PostMapping("/{id}/void")
	@PreAuthorize("hasAuthority('fin:invoice:manage')")
	@Operation(summary = "作废（申请中或开具失败）")
	public ApiResult<InvoiceVO> voidInvoice(@Parameter(description = "发票ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(invoiceService.voidInvoice(id));
	}

}
