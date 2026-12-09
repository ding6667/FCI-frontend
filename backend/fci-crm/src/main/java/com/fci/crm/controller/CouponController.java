package com.fci.crm.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.crm.dto.CouponDtos.CouponIssueCmd;
import com.fci.crm.dto.CouponDtos.CouponQuery;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponTemplateCmd;
import com.fci.crm.dto.CouponDtos.CouponUseCmd;
import com.fci.crm.dto.CouponDtos.CouponVO;
import com.fci.crm.dto.CouponDtos.CouponVerifyCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.CouponDtos.MemberCouponVO;
import com.fci.crm.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
 * 优惠券模板、发券与核销接口（REQ-MKT-001～004）。
 */
@RestController
@RequestMapping("/coupons")
@RequiredArgsConstructor
@Tag(name = "会员经营-优惠券")
public class CouponController {

	private final CouponService couponService;

	@PostMapping
	@PreAuthorize("hasAuthority('coupon:manage')")
	@Operation(summary = "新建券模板")
	public ApiResult<CouponVO> create(@Valid @RequestBody CouponTemplateCmd cmd) {
		return ApiResult.ok(couponService.createTemplate(cmd));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('coupon:manage')")
	@Operation(summary = "更新券模板（已结束不可改）")
	public ApiResult<CouponVO> update(@Parameter(description = "券模板ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody CouponTemplateCmd cmd) {
		return ApiResult.ok(couponService.updateTemplate(id, cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('coupon:view')")
	@Operation(summary = "券模板详情")
	public ApiResult<CouponVO> detail(@Parameter(description = "券模板ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(couponService.getTemplate(id));
	}

	@PostMapping("/{id}/stop")
	@PreAuthorize("hasAuthority('coupon:manage')")
	@Operation(summary = "停止发放")
	public ApiResult<CouponVO> stop(@Parameter(description = "券模板ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(couponService.stopTemplate(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('coupon:view')")
	@Operation(summary = "券模板分页查询")
	public ApiResult<PageResult<CouponVO>> page(CouponQuery query) {
		return ApiResult.ok(couponService.pageTemplates(query));
	}

	@PostMapping("/{id}/issue")
	@PreAuthorize("hasAuthority('coupon:manage')")
	@Operation(summary = "批量发券（限领/库存校验）")
	public ApiResult<List<MemberCouponVO>> issue(@Parameter(description = "券模板ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody CouponIssueCmd cmd) {
		cmd.setCouponId(id);
		return ApiResult.ok(couponService.issue(cmd));
	}

	@GetMapping("/member-coupons")
	@PreAuthorize("hasAuthority('coupon:view')")
	@Operation(summary = "会员持券分页")
	public ApiResult<PageResult<MemberCouponVO>> memberCoupons(
			@Parameter(description = "会员ID", example = "1") @RequestParam Long memberId,
			@Parameter(description = "状态：0-未使用 1-使用中 2-已使用 3-已过期 4-已退回", example = "0") @RequestParam(required = false) Integer status,
			@Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") long current,
			@Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") long size) {
		return ApiResult.ok(couponService.pageMemberCoupons(memberId, status, current, size));
	}

	@PostMapping("/verify")
	@PreAuthorize("hasAuthority('coupon:verify')")
	@Operation(summary = "核销校验（0→1 锁定并计算抵扣额）")
	public ApiResult<CouponVerifyVO> verify(@Valid @RequestBody CouponVerifyCmd cmd) {
		return ApiResult.ok(couponService.verify(cmd));
	}

	@PostMapping("/confirm")
	@PreAuthorize("hasAuthority('coupon:verify')")
	@Operation(summary = "核销确认（1→2 已使用，重复调用幂等）")
	public ApiResult<MemberCouponVO> confirm(@Valid @RequestBody CouponUseCmd cmd) {
		return ApiResult.ok(couponService.confirmUse(cmd));
	}

	@PostMapping("/rollback")
	@PreAuthorize("hasAuthority('coupon:verify')")
	@Operation(summary = "整单退款退券（部分退款返回 MKT_009）")
	public ApiResult<MemberCouponVO> rollback(@Valid @RequestBody CouponRollbackCmd cmd) {
		return ApiResult.ok(couponService.rollback(cmd));
	}

}
