package com.fci.crm.service;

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

import java.util.List;

/**
 * 优惠券服务（REQ-MKT-001～004，契约 MKT_001～009）。
 */
public interface CouponService {

	CouponVO createTemplate(CouponTemplateCmd cmd);

	CouponVO updateTemplate(Long couponId, CouponTemplateCmd cmd);

	CouponVO getTemplate(Long couponId);

	CouponVO stopTemplate(Long couponId);

	PageResult<CouponVO> pageTemplates(CouponQuery query);

	List<MemberCouponVO> issue(CouponIssueCmd cmd);

	PageResult<MemberCouponVO> pageMemberCoupons(Long memberId, Integer status, long current, long size);

	CouponVerifyVO verify(CouponVerifyCmd cmd);

	MemberCouponVO confirmUse(CouponUseCmd cmd);

	MemberCouponVO rollback(CouponRollbackCmd cmd);

}
