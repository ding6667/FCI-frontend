package com.fci.crm.controller;

import com.fci.common.api.ApiResult;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponUseCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.CouponDtos.MemberCouponVO;
import com.fci.crm.dto.MarketingDtos.ReceiptReportCmd;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.crm.dto.MemberDtos.PointsRecordVO;
import com.fci.crm.service.CouponService;
import com.fci.crm.service.MarketingService;
import com.fci.crm.service.MemberService;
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
 * CRM 内部接口，仅服务间调用；由 fci-security 的 InnerAuthFilter 校验签名与 nonce。
 *
 * <p>对外契约见 {@code com.fci.crm.api.RemoteCrmService}。</p>
 */
@RestController
@RequestMapping("/inner/crm")
@RequiredArgsConstructor
@Tag(name = "内部接口-CRM")
public class InnerCrmController {

	private final MemberService memberService;

	private final CouponService couponService;

	private final MarketingService marketingService;

	@GetMapping("/members/{id}/snapshot")
	@Operation(summary = "会员资产快照（订单域核价）")
	public ApiResult<MemberSnapshotVO> snapshot(
			@Parameter(description = "会员ID，0 表示散客", example = "1") @PathVariable Long id) {
		return ApiResult.ok(memberService.snapshot(id));
	}

	@GetMapping("/members/by-phone/snapshot")
	@Operation(summary = "按手机号取会员快照")
	public ApiResult<MemberSnapshotVO> snapshotByPhone(
			@Parameter(description = "手机号", example = "13800138000") @RequestParam String phone) {
		return ApiResult.ok(memberService.snapshot(memberService.getByPhone(phone).getId()));
	}

	@PostMapping("/members/{id}/points")
	@Operation(summary = "订单生效/退款时记账（幂等）")
	public ApiResult<PointsRecordVO> addPoints(
			@Parameter(description = "会员ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody PointsChangeCmd cmd) {
		return ApiResult.ok(memberService.changePoints(id, cmd));
	}

	@PostMapping("/coupons/verify")
	@Operation(summary = "券核销校验")
	public ApiResult<CouponVerifyVO> verify(@Valid @RequestBody CouponVerifyCmd cmd) {
		return ApiResult.ok(couponService.verify(cmd));
	}

	@PostMapping("/coupons/confirm")
	@Operation(summary = "券核销确认")
	public ApiResult<MemberCouponVO> confirm(@Valid @RequestBody CouponUseCmd cmd) {
		return ApiResult.ok(couponService.confirmUse(cmd));
	}

	@PostMapping("/coupons/rollback")
	@Operation(summary = "整单退款退券")
	public ApiResult<MemberCouponVO> rollback(@Valid @RequestBody CouponRollbackCmd cmd) {
		return ApiResult.ok(couponService.rollback(cmd));
	}

	@PostMapping("/outreach/receipt")
	@Operation(summary = "触达通道回执上报")
	public ApiResult<Void> reportReceipt(@Valid @RequestBody ReceiptReportCmd cmd) {
		marketingService.reportReceipt(cmd);
		return ApiResult.ok();
	}

}
