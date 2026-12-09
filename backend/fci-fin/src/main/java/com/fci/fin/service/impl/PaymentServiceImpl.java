package com.fci.fin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fci.common.exception.BizException;
import com.fci.fin.constant.FinConstants;
import com.fci.fin.constant.FinErrors;
import com.fci.fin.dto.PaymentDtos.PayCallbackCmd;
import com.fci.fin.dto.PaymentDtos.PayCreateCmd;
import com.fci.fin.dto.PaymentDtos.PayCreateVO;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.fin.dto.PaymentDtos.RefundCmd;
import com.fci.fin.dto.PaymentDtos.SumQuery;
import com.fci.fin.entity.Payment;
import com.fci.fin.entity.RefundLog;
import com.fci.fin.mapper.PaymentMapper;
import com.fci.fin.mapper.RefundLogMapper;
import com.fci.fin.security.OperatorContext;
import com.fci.fin.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 支付实现：流水只增不改，状态迁移走条件更新；回调先落报文再动状态。
 */
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

	private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private final PaymentMapper paymentMapper;

	private final RefundLogMapper refundLogMapper;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public PayCreateVO createPayment(PayCreateCmd cmd) {
		Long storeId = cmd.getStoreId() != null ? cmd.getStoreId() : OperatorContext.currentStoreId();
		if (storeId == null) {
			throw new BizException(FinErrors.PAY_001, "收款门店不能为空");
		}
		// TODO(跨模块): 调 fci-order 校验订单状态=待支付且 receivable_amount 与 payAmount 一致（BR-01）
		Payment duplicated = paymentMapper.selectOne(Wrappers.<Payment>lambdaQuery()
			.eq(Payment::getOrderId, cmd.getOrderId())
			.eq(Payment::getPayChannel, cmd.getPayChannel())
			.eq(Payment::getPayAmount, cmd.getPayAmount())
			.in(Payment::getPayStatus, FinConstants.PAY_WAIT, FinConstants.PAY_PAYING, FinConstants.PAY_SUCCESS)
			.orderByDesc(Payment::getId)
			.last("LIMIT 1"));
		if (duplicated != null) {
			return toCreateVO(duplicated, null);
		}
		LocalDateTime now = LocalDateTime.now();
		Payment payment = new Payment();
		payment.setPayNo("P" + now.format(NO_FMT) + System.currentTimeMillis() % 1000);
		payment.setOrderId(cmd.getOrderId());
		payment.setStoreId(storeId);
		payment.setCounterId(cmd.getCounterId());
		payment.setMemberId(cmd.getMemberId() == null ? 0L : cmd.getMemberId());
		payment.setPayChannel(cmd.getPayChannel());
		payment.setPayAmount(cmd.getPayAmount());
		payment.setFeeAmount(BigDecimal.ZERO);
		payment.setNetAmount(cmd.getPayAmount());
		payment.setRefundAmount(BigDecimal.ZERO);
		payment.setReconStatus(FinConstants.RECON_STATUS_PENDING);
		payment.setOperatorEmpId(OperatorContext.currentEmpId());
		payment.setRequestTime(now);
		boolean offlineImmediate = cmd.getPayChannel() == FinConstants.CHANNEL_CASH
				|| cmd.getPayChannel() == FinConstants.CHANNEL_BALANCE
				|| cmd.getPayChannel() == FinConstants.CHANNEL_OFFLINE_POS;
		if (offlineImmediate) {
			payment.setPayStatus(FinConstants.PAY_SUCCESS);
			payment.setCallbackTime(now);
		}
		else {
			payment.setPayStatus(FinConstants.PAY_PAYING);
		}
		paymentMapper.insert(payment);
		// TODO(跨模块): 微信/支付宝/平台代收预下单，返回真实调起参数；此处仅回演示串
		String params = offlineImmediate ? null
				: "{\"demo\":true,\"payNo\":\"" + payment.getPayNo() + "\",\"channel\":" + cmd.getPayChannel() + "}";
		return toCreateVO(payment, params);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public boolean handleCallback(PayCallbackCmd cmd) {
		if (!StringUtils.hasText(cmd.getSign())) {
			// TODO(跨模块): 按渠道 SDK 验签，验签失败 PAY_003
			throw new BizException(FinErrors.PAY_003, FinErrors.PAY_SIGN_INVALID);
		}
		String idempotentKey = cmd.getChannel() + ":" + cmd.getPlatformTradeNo();
		Payment byKey = paymentMapper.selectOne(Wrappers.<Payment>lambdaQuery()
			.eq(Payment::getIdempotentKey, idempotentKey)
			.last("LIMIT 1"));
		if (byKey != null) {
			return true;
		}
		Payment payment = paymentMapper.selectOne(Wrappers.<Payment>lambdaQuery()
			.eq(Payment::getPayNo, cmd.getOutTradeNo())
			.last("LIMIT 1"));
		if (payment == null) {
			throw new BizException(FinErrors.PAY_006, FinErrors.PAY_NOT_FOUND);
		}
		LocalDateTime now = LocalDateTime.now();
		if (cmd.getAmount() == null || payment.getPayAmount().compareTo(cmd.getAmount()) != 0) {
			// BR-01：金额不符不静默改单，落报文并标记差异
			paymentMapper.update(null, Wrappers.<Payment>lambdaUpdate()
				.eq(Payment::getId, payment.getId())
				.set(Payment::getCallbackJson, cmd.getRawBody())
				.set(Payment::getPlatformTradeNo, cmd.getPlatformTradeNo())
				.set(Payment::getCallbackTime, now)
				.set(Payment::getReconStatus, FinConstants.RECON_STATUS_DIFF));
			throw new BizException(FinErrors.PAY_001, FinErrors.PAY_AMOUNT_MISMATCH);
		}
		if (!"SUCCESS".equalsIgnoreCase(cmd.getTradeStatus())) {
			paymentMapper.update(null, Wrappers.<Payment>lambdaUpdate()
				.eq(Payment::getId, payment.getId())
				.in(Payment::getPayStatus, FinConstants.PAY_WAIT, FinConstants.PAY_PAYING)
				.set(Payment::getPayStatus, FinConstants.PAY_FAILED)
				.set(Payment::getCallbackJson, cmd.getRawBody())
				.set(Payment::getPlatformTradeNo, cmd.getPlatformTradeNo())
				.set(Payment::getCallbackTime, now));
			return true;
		}
		BigDecimal fee = cmd.getFeeAmount() == null ? BigDecimal.ZERO : cmd.getFeeAmount();
		int rows = paymentMapper.update(null, Wrappers.<Payment>lambdaUpdate()
			.eq(Payment::getId, payment.getId())
			.in(Payment::getPayStatus, FinConstants.PAY_WAIT, FinConstants.PAY_PAYING, FinConstants.PAY_SUCCESS)
			.set(Payment::getPayStatus, FinConstants.PAY_SUCCESS)
			.set(Payment::getPlatformTradeNo, cmd.getPlatformTradeNo())
			.set(Payment::getFeeAmount, fee)
			.setSql("net_amount = pay_amount - {0}", fee)
			.set(Payment::getCallbackTime, cmd.getPaidTime() == null ? now : cmd.getPaidTime())
			.set(Payment::getCallbackJson, cmd.getRawBody())
			.set(Payment::getIdempotentKey, idempotentKey)
			.set(Payment::getReconStatus, FinConstants.RECON_STATUS_PENDING));
		// TODO(跨模块): 调 fci-order payOrder 推进订单支付状态，并发积分（fci-crm addPoints）
		return rows > 0;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String refund(RefundCmd cmd) {
		if (StringUtils.hasText(cmd.getIdempotentKey())) {
			RefundLog duplicated = refundLogMapper.selectOne(Wrappers.<RefundLog>lambdaQuery()
				.eq(RefundLog::getIdempotentKey, cmd.getIdempotentKey())
				.last("LIMIT 1"));
			if (duplicated != null) {
				return duplicated.getRefundNo();
			}
		}
		Payment payment = paymentMapper.selectById(cmd.getPayId());
		if (payment == null) {
			throw new BizException(FinErrors.PAY_006, FinErrors.PAY_NOT_FOUND);
		}
		if (payment.getPayStatus() != FinConstants.PAY_SUCCESS
				&& payment.getPayStatus() != FinConstants.PAY_PARTIAL_REFUND) {
			throw new BizException(FinErrors.PAY_005, FinErrors.PAY_NOT_SUCCESS);
		}
		BigDecimal refunded = payment.getRefundAmount() == null ? BigDecimal.ZERO : payment.getRefundAmount();
		BigDecimal availableAmount = payment.getPayAmount().subtract(refunded);
		if (cmd.getAmount() == null || cmd.getAmount().signum() <= 0
				|| cmd.getAmount().compareTo(availableAmount) > 0) {
			throw new BizException(FinErrors.PAY_004, FinErrors.PAY_REFUND_EXCEEDED);
		}
		BigDecimal after = refunded.add(cmd.getAmount());
		boolean full = after.compareTo(payment.getPayAmount()) >= 0;
		RefundLog log = new RefundLog();
		log.setPayId(payment.getId());
		log.setPayNo(payment.getPayNo());
		log.setRefundNo("RF" + LocalDateTime.now().format(NO_FMT) + System.currentTimeMillis() % 1000);
		log.setRefundAmount(cmd.getAmount());
		log.setIdempotentKey(cmd.getIdempotentKey());
		log.setReason(cmd.getReason());
		boolean immediate = payment.getPayChannel() == FinConstants.CHANNEL_CASH
				|| payment.getPayChannel() == FinConstants.CHANNEL_BALANCE
				|| payment.getPayChannel() == FinConstants.CHANNEL_OFFLINE_POS;
		// TODO(跨模块): 平台渠道退款需调渠道退款接口并等待回执，当前记「发起」
		log.setRefundStatus(immediate ? 1 : 0);
		refundLogMapper.insert(log);
		int rows = paymentMapper.update(null, Wrappers.<Payment>lambdaUpdate()
			.eq(Payment::getId, payment.getId())
			.in(Payment::getPayStatus, FinConstants.PAY_SUCCESS, FinConstants.PAY_PARTIAL_REFUND)
			.setSql("refund_amount = refund_amount + {0}", cmd.getAmount())
			.set(Payment::getPayStatus, full ? FinConstants.PAY_FULL_REFUND : FinConstants.PAY_PARTIAL_REFUND));
		if (rows == 0) {
			throw new BizException(FinErrors.PAY_005, FinErrors.PAY_NOT_SUCCESS);
		}
		// TODO(跨模块): 退款同步扣回积分（fci-crm）、整单退款退券（fci-crm rollbackCoupon），由售后域编排
		return log.getRefundNo();
	}

	@Override
	public List<PaymentVO> getByOrder(Long orderId) {
		List<Payment> payments = paymentMapper.selectList(Wrappers.<Payment>lambdaQuery()
			.eq(Payment::getOrderId, orderId)
			.orderByAsc(Payment::getId));
		if (payments.isEmpty()) {
			throw new BizException(FinErrors.PAY_006, FinErrors.PAY_NOT_FOUND);
		}
		return payments.stream().map(this::toVO).toList();
	}

	@Override
	public PaymentVO getByPayNo(String payNo) {
		Payment payment = paymentMapper.selectOne(Wrappers.<Payment>lambdaQuery()
			.eq(Payment::getPayNo, payNo)
			.last("LIMIT 1"));
		if (payment == null) {
			throw new BizException(FinErrors.PAY_006, FinErrors.PAY_NOT_FOUND);
		}
		return toVO(payment);
	}

	@Override
	public BigDecimal sumReceived(SumQuery query) {
		LocalDateTime start = query.getBizDate().atStartOfDay();
		LocalDateTime end = start.plusDays(1);
		List<Map<String, Object>> rows = paymentMapper.selectMaps(Wrappers.<Payment>query()
			.select("COALESCE(SUM(pay_amount - refund_amount), 0) AS total")
			.eq("store_id", query.getStoreId())
			.in("pay_status", FinConstants.PAY_SUCCESS, FinConstants.PAY_PARTIAL_REFUND)
			.eq(query.getChannel() != null, "pay_channel", query.getChannel())
			.ge("create_time", start)
			.lt("create_time", end));
		if (rows.isEmpty() || rows.get(0).get("total") == null) {
			return BigDecimal.ZERO;
		}
		return new BigDecimal(rows.get(0).get("total").toString());
	}

	private PayCreateVO toCreateVO(Payment payment, String platformParams) {
		PayCreateVO vo = new PayCreateVO();
		vo.setPayNo(payment.getPayNo());
		vo.setPayStatus(payment.getPayStatus());
		vo.setPayAmount(payment.getPayAmount());
		vo.setPayChannel(payment.getPayChannel());
		vo.setPlatformParams(platformParams);
		vo.setRequestTime(payment.getRequestTime());
		vo.setExpireTime(payment.getRequestTime() == null ? null : payment.getRequestTime().plusMinutes(15));
		return vo;
	}

	private PaymentVO toVO(Payment payment) {
		PaymentVO vo = new PaymentVO();
		vo.setId(payment.getId());
		vo.setPayNo(payment.getPayNo());
		vo.setOrderId(payment.getOrderId());
		vo.setStoreId(payment.getStoreId());
		vo.setCounterId(payment.getCounterId());
		vo.setMemberId(payment.getMemberId());
		vo.setPlatformTradeNo(payment.getPlatformTradeNo());
		vo.setPayChannel(payment.getPayChannel());
		vo.setPayAmount(payment.getPayAmount());
		vo.setFeeAmount(payment.getFeeAmount());
		vo.setNetAmount(payment.getNetAmount());
		vo.setRefundAmount(payment.getRefundAmount());
		vo.setPayStatus(payment.getPayStatus());
		vo.setReconStatus(payment.getReconStatus());
		vo.setRequestTime(payment.getRequestTime());
		vo.setCallbackTime(payment.getCallbackTime());
		vo.setCreateTime(payment.getCreateTime());
		return vo;
	}

}
