package com.fci.crm.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.crm.dto.MemberDtos.MemberLevelVO;
import com.fci.crm.dto.MemberDtos.MemberQuery;
import com.fci.crm.dto.MemberDtos.MemberRegisterCmd;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.crm.dto.MemberDtos.MemberUpdateCmd;
import com.fci.crm.dto.MemberDtos.MemberVO;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.crm.dto.MemberDtos.PointsRecordVO;
import com.fci.crm.service.MemberService;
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
 * 会员档案与积分接口（REQ-MEMBER-001～007）。
 */
@RestController
@RequestMapping("/members")
@RequiredArgsConstructor
@Tag(name = "会员经营-会员档案")
public class MemberController {

	private final MemberService memberService;

	@PostMapping
	@PreAuthorize("hasAuthority('member:manage')")
	@Operation(summary = "会员注册（手机号幂等）")
	public ApiResult<MemberVO> register(@Valid @RequestBody MemberRegisterCmd cmd) {
		return ApiResult.ok(memberService.register(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('member:view')")
	@Operation(summary = "会员详情")
	public ApiResult<MemberVO> detail(@Parameter(description = "会员ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(memberService.getMember(id));
	}

	@GetMapping("/by-phone")
	@PreAuthorize("hasAuthority('member:view')")
	@Operation(summary = "按手机号查询会员")
	public ApiResult<MemberVO> byPhone(
			@Parameter(description = "手机号", example = "13800138000") @RequestParam String phone) {
		return ApiResult.ok(memberService.getByPhone(phone));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('member:view')")
	@Operation(summary = "会员分页查询")
	public ApiResult<PageResult<MemberVO>> page(MemberQuery query) {
		return ApiResult.ok(memberService.pageMembers(query));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('member:manage')")
	@Operation(summary = "更新会员资料")
	public ApiResult<MemberVO> update(@Parameter(description = "会员ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody MemberUpdateCmd cmd) {
		return ApiResult.ok(memberService.updateMember(id, cmd));
	}

	@PostMapping("/{id}/cancel")
	@PreAuthorize("hasAuthority('member:manage')")
	@Operation(summary = "会员注销（零积分且无可用券，TODO 校验未完成订单）")
	public ApiResult<Void> cancel(@Parameter(description = "会员ID", example = "1") @PathVariable Long id) {
		memberService.cancelMember(id);
		return ApiResult.ok();
	}

	@PostMapping("/{id}/points")
	@PreAuthorize("hasAuthority('member:points')")
	@Operation(summary = "积分调整（幂等：source+changeType+refNo）")
	public ApiResult<PointsRecordVO> changePoints(
			@Parameter(description = "会员ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody PointsChangeCmd cmd) {
		return ApiResult.ok(memberService.changePoints(id, cmd));
	}

	@GetMapping("/{id}/points")
	@PreAuthorize("hasAuthority('member:view')")
	@Operation(summary = "积分流水分页")
	public ApiResult<PageResult<PointsRecordVO>> points(
			@Parameter(description = "会员ID", example = "1") @PathVariable Long id,
			@Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") long current,
			@Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") long size) {
		return ApiResult.ok(memberService.pagePoints(id, current, size));
	}

	@GetMapping("/{id}/snapshot")
	@PreAuthorize("hasAuthority('member:view')")
	@Operation(summary = "会员资产快照（等级折扣率/积分倍率）")
	public ApiResult<MemberSnapshotVO> snapshot(
			@Parameter(description = "会员ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(memberService.snapshot(id));
	}

	@GetMapping("/levels")
	@PreAuthorize("hasAuthority('member:view')")
	@Operation(summary = "会员等级配置列表")
	public ApiResult<List<MemberLevelVO>> levels() {
		return ApiResult.ok(memberService.listLevels());
	}

}
