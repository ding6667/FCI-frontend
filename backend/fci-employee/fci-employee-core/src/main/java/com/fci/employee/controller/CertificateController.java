package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.employee.dto.CertificateSaveCmd;
import com.fci.employee.dto.CertificateVO;
import com.fci.employee.service.CertificateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 员工证照接口（hr-phase2-design.md §4.5）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/certificates")
@Tag(name = "员工证照")
public class CertificateController {

	private final CertificateService certificateService;

	@GetMapping
	@PreAuthorize("hasAuthority('hr:cert') or #employeeId == T(com.fci.employee.security.OperatorContext).currentEmpId()")
	@Operation(summary = "按员工查询证照（本人或 hr:cert）")
	public ApiResult<List<CertificateVO>> list(@RequestParam Long employeeId) {
		return ApiResult.ok(certificateService.listByEmployee(employeeId));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('hr:cert')")
	@Operation(summary = "新增证照")
	public ApiResult<Long> create(@Valid @RequestBody CertificateSaveCmd cmd) {
		return ApiResult.ok(certificateService.create(cmd));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('hr:cert')")
	@Operation(summary = "更新证照")
	public ApiResult<Void> update(@PathVariable Long id, @Valid @RequestBody CertificateSaveCmd cmd) {
		certificateService.update(id, cmd);
		return ApiResult.ok();
	}

	@GetMapping("/expiring")
	@PreAuthorize("hasAuthority('hr:cert')")
	@Operation(summary = "证照到期预警")
	public ApiResult<List<CertificateVO>> expiring(@RequestParam(required = false) Integer days,
			@RequestParam(required = false) Long storeId) {
		return ApiResult.ok(certificateService.expiring(days, storeId));
	}

}