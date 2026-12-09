package com.fci.crm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.crm.constant.CrmConstants;
import com.fci.crm.constant.CrmErrors;
import com.fci.crm.dto.CouponDtos.CouponIssueCmd;
import com.fci.crm.dto.CouponDtos.CouponQuery;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponTemplateCmd;
import com.fci.crm.dto.CouponDtos.CouponUseCmd;
import com.fci.crm.dto.CouponDtos.CouponVO;
import com.fci.crm.dto.CouponDtos.CouponVerifyCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.CouponDtos.MemberCouponVO;
import com.fci.crm.entity.Coupon;
import com.fci.crm.entity.Member;
import com.fci.crm.entity.MemberCoupon;
import com.fci.crm.mapper.CouponMapper;
import com.fci.crm.mapper.MemberCouponMapper;
import com.fci.crm.mapper.MemberMapper;
import com.fci.crm.service.CouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 优惠券实现：模板与持券实例分表，核销走 0→1（锁定）→2（已用）两段式状态机。
 */
@Service
@RequiredArgsConstructor
public class CouponServiceImpl implements CouponService {

	private static final DateTimeFormatter CODE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private final CouponMapper couponMapper;

	private final MemberCouponMapper memberCouponMapper;

	private final MemberMapper memberMapper;

	@Override
	public CouponVO createTemplate(CouponTemplateCmd cmd) {
		validateTemplate(cmd);
		Coupon coupon = new Coupon();
		coupon.setCouponNo("C" + LocalDateTime.now().format(CODE_FMT) + System.currentTimeMillis() % 1000);
		fillTemplate(coupon, cmd);
		coupon.setIssuedNum(0);
		coupon.setUsedNum(0);
		coupon.setStatus(cmd.getStatus() == null ? CrmConstants.COUPON_ISSUING : cmd.getStatus());
		couponMapper.insert(coupon);
		return toVO(coupon);
	}

	@Override
	public CouponVO updateTemplate(Long couponId, CouponTemplateCmd cmd) {
		Coupon coupon = requireCoupon(couponId);
		if (coupon.getStatus() != null && coupon.getStatus() == CrmConstants.COUPON_FINISHED) {
			throw new BizException(CrmErrors.MKT_006, CrmErrors.COUPON_STATE_ERROR);
		}
		validateTemplate(cmd);
		Coupon update = new Coupon();
		update.setId(couponId);
		fillTemplate(update, cmd);
		couponMapper.updateById(update);
		return toVO(requireCoupon(couponId));
	}

	@Override
	public CouponVO getTemplate(Long couponId) {
		return toVO(requireCoupon(couponId));
	}

	@Override
	public CouponVO stopTemplate(Long couponId) {
		requireCoupon(couponId);
		couponMapper.update(null, Wrappers.<Coupon>lambdaUpdate()
			.eq(Coupon::getId, couponId)
			.set(Coupon::getStatus, CrmConstants.COUPON_STOPPED));
		return toVO(requireCoupon(couponId));
	}

	@Override
	public PageResult<CouponVO> pageTemplates(CouponQuery query) {
		Page<Coupon> page = couponMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()),
				Wrappers.<Coupon>lambdaQuery()
					.like(StringUtils.hasText(query.getCouponNo()), Coupon::getCouponNo, query.getCouponNo())
					.like(StringUtils.hasText(query.getCouponName()), Coupon::getCouponName, query.getCouponName())
					.eq(query.getCouponType() != null, Coupon::getCouponType, query.getCouponType())
					.eq(query.getStatus() != null, Coupon::getStatus, query.getStatus())
					.orderByDesc(Coupon::getId));
		List<CouponVO> records = page.getRecords().stream().map(this::toVO).toList();
		return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public List<MemberCouponVO> issue(CouponIssueCmd cmd) {
		Coupon coupon = requireCoupon(cmd.getCouponId());
		if (coupon.getStatus() != CrmConstants.COUPON_ISSUING) {
			throw new BizException(CrmErrors.MKT_006, CrmErrors.COUPON_STATE_ERROR);
		}
		LocalDateTime now = LocalDateTime.now();
		List<MemberCouponVO> issued = new ArrayList<>();
		for (Long memberId : cmd.getMemberIds()) {
			Member member = memberMapper.selectById(memberId);
			if (member == null || member.getStatus() != CrmConstants.MEMBER_ACTIVE) {
				continue;
			}
			Long owned = memberCouponMapper.selectCount(Wrappers.<MemberCoupon>lambdaQuery()
				.eq(MemberCoupon::getMemberId, memberId)
				.eq(MemberCoupon::getCouponId, coupon.getId()));
			int limit = coupon.getPerMemberLimit() == null ? 1 : coupon.getPerMemberLimit();
			if (owned != null && owned >= limit) {
				throw new BizException(CrmErrors.MKT_007, CrmErrors.COUPON_LIMIT_EXCEEDED);
			}
			if (coupon.getTotalNum() != null && coupon.getTotalNum() >= 0
					&& coupon.getIssuedNum() != null && coupon.getIssuedNum() >= coupon.getTotalNum()) {
				throw new BizException(CrmErrors.MKT_008, CrmErrors.COUPON_SOLD_OUT);
			}
			MemberCoupon mc = new MemberCoupon();
			mc.setMemberId(memberId);
			mc.setCouponId(coupon.getId());
			mc.setCouponCode("MC" + now.format(CODE_FMT) + memberId);
			mc.setReceiveTime(now);
			mc.setReceiveChannel(StringUtils.hasText(cmd.getChannel()) ? cmd.getChannel() : "MKT");
			if (coupon.getValidType() != null && coupon.getValidType() == 2) {
				mc.setValidFrom(now);
				int days = coupon.getValidDays() == null ? 7 : coupon.getValidDays();
				mc.setValidTo(now.plusDays(days));
			}
			else {
				mc.setValidFrom(coupon.getValidFrom());
				mc.setValidTo(coupon.getValidTo());
			}
			mc.setStatus(CrmConstants.COUPON_UNUSED);
			memberCouponMapper.insert(mc);
			couponMapper.update(null, Wrappers.<Coupon>lambdaUpdate()
				.eq(Coupon::getId, coupon.getId())
				.setSql("issued_num = issued_num + 1"));
			issued.add(toVO(mc, coupon));
		}
		return issued;
	}

	@Override
	public PageResult<MemberCouponVO> pageMemberCoupons(Long memberId, Integer status, long current, long size) {
		Page<MemberCoupon> page = memberCouponMapper.selectPage(new Page<>(current, size),
				Wrappers.<MemberCoupon>lambdaQuery()
					.eq(MemberCoupon::getMemberId, memberId)
					.eq(status != null, MemberCoupon::getStatus, status)
					.orderByDesc(MemberCoupon::getId));
		Map<Long, Coupon> coupons = loadCoupons(page.getRecords());
		List<MemberCouponVO> records = page.getRecords().stream()
			.map(mc -> toVO(mc, coupons.get(mc.getCouponId())))
			.toList();
		return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
	}

	@Override
	public CouponVerifyVO verify(CouponVerifyCmd cmd) {
		MemberCoupon mc = requireMemberCoupon(cmd.getCouponCode());
		LocalDateTime now = LocalDateTime.now();
		if (mc.getStatus() == CrmConstants.COUPON_UNUSED && mc.getValidTo() != null && mc.getValidTo().isBefore(now)) {
			memberCouponMapper.update(null, Wrappers.<MemberCoupon>lambdaUpdate()
				.eq(MemberCoupon::getId, mc.getId())
				.eq(MemberCoupon::getStatus, CrmConstants.COUPON_UNUSED)
				.set(MemberCoupon::getStatus, CrmConstants.COUPON_EXPIRED));
			throw new BizException(CrmErrors.MKT_002, CrmErrors.COUPON_EXPIRED);
		}
		if (mc.getStatus() == CrmConstants.COUPON_EXPIRED
				|| (mc.getValidTo() != null && mc.getValidTo().isBefore(now))) {
			throw new BizException(CrmErrors.MKT_002, CrmErrors.COUPON_EXPIRED);
		}
		if (mc.getStatus() != CrmConstants.COUPON_UNUSED) {
			throw new BizException(CrmErrors.MKT_006, CrmErrors.COUPON_STATE_ERROR);
		}
		Coupon coupon = requireCoupon(mc.getCouponId());
		if (coupon.getThresholdAmount() != null && cmd.getOrderAmount().compareTo(coupon.getThresholdAmount()) < 0) {
			throw new BizException(CrmErrors.MKT_003, CrmErrors.COUPON_THRESHOLD_NOT_MET);
		}
		if (StringUtils.hasText(coupon.getChannelLimit()) && StringUtils.hasText(cmd.getChannel())) {
			boolean channelOk = List.of(coupon.getChannelLimit().split(",")).stream()
				.map(String::trim)
				.anyMatch(c -> c.equalsIgnoreCase(cmd.getChannel()));
			if (!channelOk) {
				throw new BizException(CrmErrors.MKT_005, CrmErrors.COUPON_CHANNEL_MISMATCH);
			}
		}
		if (coupon.getStackable() != null && coupon.getStackable() == 0 && Boolean.TRUE.equals(cmd.getPromoApplied())) {
			throw new BizException(CrmErrors.MKT_004, CrmErrors.COUPON_NOT_STACKABLE);
		}
		BigDecimal discount = calcDiscount(coupon, cmd.getOrderAmount());
		int rows = memberCouponMapper.update(null, Wrappers.<MemberCoupon>lambdaUpdate()
			.eq(MemberCoupon::getId, mc.getId())
			.eq(MemberCoupon::getStatus, CrmConstants.COUPON_UNUSED)
			.set(MemberCoupon::getStatus, CrmConstants.COUPON_IN_USE)
			.set(MemberCoupon::getDiscountAmount, discount)
			.set(cmd.getOrderId() != null, MemberCoupon::getOrderId, cmd.getOrderId()));
		if (rows == 0) {
			throw new BizException(CrmErrors.MKT_006, CrmErrors.COUPON_STATE_ERROR);
		}
		CouponVerifyVO vo = new CouponVerifyVO();
		vo.setCouponCode(mc.getCouponCode());
		vo.setMemberId(mc.getMemberId());
		vo.setDiscountAmount(discount);
		vo.setPayableAmount(cmd.getOrderAmount().subtract(discount).max(BigDecimal.ZERO));
		return vo;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public MemberCouponVO confirmUse(CouponUseCmd cmd) {
		MemberCoupon mc = requireMemberCoupon(cmd.getCouponCode());
		if (mc.getStatus() == CrmConstants.COUPON_USED) {
			return toVO(mc, couponMapper.selectById(mc.getCouponId()));
		}
		if (mc.getStatus() != CrmConstants.COUPON_IN_USE) {
			throw new BizException(CrmErrors.MKT_006, CrmErrors.COUPON_STATE_ERROR);
		}
		int rows = memberCouponMapper.update(null, Wrappers.<MemberCoupon>lambdaUpdate()
			.eq(MemberCoupon::getId, mc.getId())
			.eq(MemberCoupon::getStatus, CrmConstants.COUPON_IN_USE)
			.set(MemberCoupon::getStatus, CrmConstants.COUPON_USED)
			.set(MemberCoupon::getUseTime, LocalDateTime.now())
			.set(MemberCoupon::getOrderId, cmd.getOrderId()));
		if (rows > 0) {
			couponMapper.update(null, Wrappers.<Coupon>lambdaUpdate()
				.eq(Coupon::getId, mc.getCouponId())
				.setSql("used_num = used_num + 1"));
		}
		MemberCoupon updated = memberCouponMapper.selectById(mc.getId());
		return toVO(updated, couponMapper.selectById(mc.getCouponId()));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public MemberCouponVO rollback(CouponRollbackCmd cmd) {
		MemberCoupon mc = requireMemberCoupon(cmd.getCouponCode());
		if (mc.getStatus() == CrmConstants.COUPON_ROLLED_BACK) {
			return toVO(mc, couponMapper.selectById(mc.getCouponId()));
		}
		if (!Boolean.TRUE.equals(cmd.getFullRefund())) {
			throw new BizException(CrmErrors.MKT_009, CrmErrors.COUPON_PARTIAL_REFUND);
		}
		if (mc.getStatus() != CrmConstants.COUPON_USED) {
			throw new BizException(CrmErrors.MKT_006, CrmErrors.COUPON_STATE_ERROR);
		}
		boolean expired = mc.getValidTo() != null && mc.getValidTo().isBefore(LocalDateTime.now());
		memberCouponMapper.update(null, Wrappers.<MemberCoupon>lambdaUpdate()
			.eq(MemberCoupon::getId, mc.getId())
			.eq(MemberCoupon::getStatus, CrmConstants.COUPON_USED)
			.set(MemberCoupon::getStatus, expired ? CrmConstants.COUPON_EXPIRED : CrmConstants.COUPON_UNUSED)
			.set(MemberCoupon::getRollbackReason, cmd.getReason()));
		couponMapper.update(null, Wrappers.<Coupon>lambdaUpdate()
			.eq(Coupon::getId, mc.getCouponId())
			.gt(Coupon::getUsedNum, 0)
			.setSql("used_num = used_num - 1"));
		MemberCoupon updated = memberCouponMapper.selectById(mc.getId());
		return toVO(updated, couponMapper.selectById(mc.getCouponId()));
	}

	private void validateTemplate(CouponTemplateCmd cmd) {
		int validType = cmd.getValidType() == null ? 2 : cmd.getValidType();
		if (validType == 1 && (cmd.getValidFrom() == null || cmd.getValidTo() == null)) {
			throw new BizException(CrmErrors.MKT_001, "固定区间券必须提供生效与失效时间");
		}
		if (validType == 2 && cmd.getValidDays() == null) {
			throw new BizException(CrmErrors.MKT_001, "领取后 N 天券必须提供有效天数");
		}
		if (cmd.getCouponType() != null && cmd.getCouponType() == 1 && cmd.getDiscountAmount() == null) {
			throw new BizException(CrmErrors.MKT_001, "满减券必须提供减免金额");
		}
		if (cmd.getCouponType() != null && cmd.getCouponType() == 2 && cmd.getDiscountRate() == null) {
			throw new BizException(CrmErrors.MKT_001, "折扣券必须提供折扣率");
		}
	}

	private void fillTemplate(Coupon coupon, CouponTemplateCmd cmd) {
		coupon.setCouponName(cmd.getCouponName());
		coupon.setCouponType(cmd.getCouponType());
		coupon.setDiscountAmount(cmd.getDiscountAmount());
		coupon.setDiscountRate(cmd.getDiscountRate());
		coupon.setThresholdAmount(cmd.getThresholdAmount());
		coupon.setScopeType(cmd.getScopeType());
		coupon.setScopeJson(cmd.getScopeJson());
		coupon.setValidType(cmd.getValidType());
		coupon.setValidFrom(cmd.getValidFrom());
		coupon.setValidTo(cmd.getValidTo());
		coupon.setValidDays(cmd.getValidDays());
		coupon.setTotalNum(cmd.getTotalNum());
		coupon.setPerMemberLimit(cmd.getPerMemberLimit());
		coupon.setStackable(cmd.getStackable());
		coupon.setChannelLimit(cmd.getChannelLimit());
		coupon.setCostBearer(cmd.getCostBearer());
	}

	/**
	 * 满减：不超过订单金额；折扣：按折扣率计算并保留 2 位。
	 */
	private BigDecimal calcDiscount(Coupon coupon, BigDecimal orderAmount) {
		BigDecimal discount;
		if (coupon.getCouponType() != null && coupon.getCouponType() == 2) {
			BigDecimal rate = coupon.getDiscountRate() == null ? BigDecimal.ONE : coupon.getDiscountRate();
			discount = orderAmount.multiply(BigDecimal.ONE.subtract(rate)).setScale(2, RoundingMode.HALF_UP);
		}
		else {
			discount = coupon.getDiscountAmount() == null ? BigDecimal.ZERO : coupon.getDiscountAmount();
		}
		return discount.max(BigDecimal.ZERO).min(orderAmount);
	}

	private Coupon requireCoupon(Long couponId) {
		Coupon coupon = couponId == null ? null : couponMapper.selectById(couponId);
		if (coupon == null) {
			throw new BizException(CrmErrors.MKT_001, CrmErrors.COUPON_NOT_FOUND);
		}
		return coupon;
	}

	private MemberCoupon requireMemberCoupon(String couponCode) {
		MemberCoupon mc = StringUtils.hasText(couponCode)
				? memberCouponMapper.selectOne(Wrappers.<MemberCoupon>lambdaQuery()
					.eq(MemberCoupon::getCouponCode, couponCode)
					.last("LIMIT 1"))
				: null;
		if (mc == null) {
			throw new BizException(CrmErrors.MKT_001, CrmErrors.COUPON_NOT_FOUND);
		}
		return mc;
	}

	private Map<Long, Coupon> loadCoupons(List<MemberCoupon> rows) {
		List<Long> ids = rows.stream().map(MemberCoupon::getCouponId).distinct().toList();
		if (ids.isEmpty()) {
			return Map.of();
		}
		return couponMapper.selectBatchIds(ids).stream()
			.collect(Collectors.toMap(Coupon::getId, Function.identity()));
	}

	private CouponVO toVO(Coupon coupon) {
		CouponVO vo = new CouponVO();
		vo.setId(coupon.getId());
		vo.setCouponNo(coupon.getCouponNo());
		vo.setCouponName(coupon.getCouponName());
		vo.setCouponType(coupon.getCouponType());
		vo.setDiscountAmount(coupon.getDiscountAmount());
		vo.setDiscountRate(coupon.getDiscountRate());
		vo.setThresholdAmount(coupon.getThresholdAmount());
		vo.setScopeType(coupon.getScopeType());
		vo.setScopeJson(coupon.getScopeJson());
		vo.setValidType(coupon.getValidType());
		vo.setValidFrom(coupon.getValidFrom());
		vo.setValidTo(coupon.getValidTo());
		vo.setValidDays(coupon.getValidDays());
		vo.setTotalNum(coupon.getTotalNum());
		vo.setIssuedNum(coupon.getIssuedNum());
		vo.setUsedNum(coupon.getUsedNum());
		vo.setPerMemberLimit(coupon.getPerMemberLimit());
		vo.setStackable(coupon.getStackable());
		vo.setChannelLimit(coupon.getChannelLimit());
		vo.setCostBearer(coupon.getCostBearer());
		vo.setStatus(coupon.getStatus());
		vo.setCreateTime(coupon.getCreateTime());
		return vo;
	}

	private MemberCouponVO toVO(MemberCoupon mc, Coupon coupon) {
		MemberCouponVO vo = new MemberCouponVO();
		vo.setId(mc.getId());
		vo.setMemberId(mc.getMemberId());
		vo.setCouponId(mc.getCouponId());
		vo.setCouponCode(mc.getCouponCode());
		vo.setReceiveTime(mc.getReceiveTime());
		vo.setValidFrom(mc.getValidFrom());
		vo.setValidTo(mc.getValidTo());
		vo.setDiscountAmount(mc.getDiscountAmount());
		vo.setStatus(mc.getStatus());
		vo.setUseTime(mc.getUseTime());
		vo.setOrderId(mc.getOrderId());
		vo.setVerifyStoreId(mc.getVerifyStoreId());
		if (coupon != null) {
			vo.setCouponName(coupon.getCouponName());
			vo.setThresholdAmount(coupon.getThresholdAmount());
		}
		return vo;
	}

}
