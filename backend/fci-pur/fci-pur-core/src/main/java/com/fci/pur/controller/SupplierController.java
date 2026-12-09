package com.fci.pur.controller;

import com.fci.common.api.ApiResult;
import com.fci.pur.dto.CertificateSaveCmd;
import com.fci.pur.dto.SupplierCertificateVO;
import com.fci.pur.dto.SupplierSaveCmd;
import com.fci.pur.dto.SupplierVO;
import com.fci.pur.service.SupplierService;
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

import java.util.List;

/**
 * 供应商档案接口（REQ-SCM-006、UC-PUR-001/UC-PUR-007）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/suppliers")
@Tag(name = "供应商档案")
public class SupplierController {

	private final SupplierService supplierService;

	@PostMapping
	@Operation(summary = "新建或修改供应商档案（编码唯一）")
	public ApiResult<Long> save(@Valid @RequestBody SupplierSaveCmd cmd) {
		return ApiResult.ok(supplierService.save(cmd));
	}

	@GetMapping("/{id}")
	@Operation(summary = "供应商详情（含证照清单）")
	public ApiResult<SupplierVO> getById(
			@Parameter(description = "供应商ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(supplierService.getById(id));
	}

	@GetMapping
	@Operation(summary = "供应商列表（按名称关键词与合作状态筛选）")
	public ApiResult<List<SupplierVO>> list(
			@Parameter(description = "名称关键词", example = "猕猴桃") @RequestParam(required = false) String keyword,
			@Parameter(description = "合作状态：0-暂停 1-合作中 2-黑名单", example = "1")
			@RequestParam(required = false) Byte coopStatus) {
		return ApiResult.ok(supplierService.list(keyword, coopStatus));
	}

	@GetMapping("/{id}/qualification")
	@Operation(summary = "资质校验（BR-09，缺失或过期即阻断下单与验收）")
	public ApiResult<com.fci.pur.api.SupplierQualificationVO> checkQualification(
			@Parameter(description = "供应商ID", example = "1") @PathVariable Long id,
			@Parameter(description = "指定证照类型，空则校验默认三项", example = "QUARANTINE")
			@RequestParam(required = false) List<String> certTypes) {
		return ApiResult.ok(supplierService.checkQualification(id, certTypes));
	}

	@PostMapping("/certificates")
	@Operation(summary = "新建或修改证照记录")
	public ApiResult<Long> saveCertificate(@Valid @RequestBody CertificateSaveCmd cmd) {
		return ApiResult.ok(supplierService.saveCertificate(cmd));
	}

	@GetMapping("/{id}/certificates")
	@Operation(summary = "证照清单（含剩余有效天数）")
	public ApiResult<List<SupplierCertificateVO>> listCertificates(
			@Parameter(description = "供应商ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(supplierService.listCertificates(id));
	}

	@GetMapping("/certificates/expiring")
	@Operation(summary = "证照到期预警（默认 30 天内）")
	public ApiResult<List<SupplierCertificateVO>> expiring(
			@Parameter(description = "预警窗口天数", example = "30") @RequestParam(required = false) Integer days) {
		return ApiResult.ok(supplierService.listExpiring(days));
	}

}