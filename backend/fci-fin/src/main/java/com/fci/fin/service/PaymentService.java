package com.fci.fin.service;

import com.fci.fin.dto.PaymentDtos.PayCallbackCmd;
import com.fci.fin.dto.PaymentDtos.PayCreateCmd;
import com.fci.fin.dto.PaymentDtos.PayCreateVO;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.fin.dto.PaymentDtos.RefundCmd;
import com.fci.fin.dto.PaymentDtos.SumQuery;

import java.math.BigDecimal;
import java.util.List;

/**
 * 支付服务（契约 PaymentService，PAY_001～007）。
 */
public interface PaymentService {

	PayCreateVO createPayment(PayCreateCmd cmd);

	boolean handleCallback(PayCallbackCmd cmd);

	String refund(RefundCmd cmd);

	List<PaymentVO> getByOrder(Long orderId);

	PaymentVO getByPayNo(String payNo);

	BigDecimal sumReceived(SumQuery query);

}
