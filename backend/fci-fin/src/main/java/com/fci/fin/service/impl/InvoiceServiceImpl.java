package com.fci.fin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.fin.constant.FinConstants;
import com.fci.fin.constant.FinErrors;
import com.fci.fin.dto.InvoiceDtos.InvoiceApplyCmd;
import com.fci.fin.dto.InvoiceDtos.InvoiceIssueCmd;
import com.fci.fin.dto.InvoiceDtos.InvoiceQuery;
import com.fci.fin.dto.InvoiceDtos.InvoiceRedCmd;
import com.fci.fin.dto.InvoiceDtos.InvoiceVO;
import com.fci.fin.entity.Invoice;
import com.fci.fin.mapper.InvoiceMapper;
import com.fci.fin.security.OperatorContext;
import com.fci.fin.service.InvoiceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 发票实现：申请 → 开具/失败 → 红冲/作废。
 *
 * <p>真实开票需对接电子发票平台（TODO），本服务维护状态机与留痕。</p>
 */
@Service
@RequiredArgsConstructor
public class InvoiceServiceImpl implements InvoiceService {

	private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private final InvoiceMapper invoiceMapper;

	@Override
	public InvoiceVO apply(InvoiceApplyCmd cmd) {
		if (cmd.getTitleType() != null && cmd.getTitleType() == FinConstants.TITLE_COMPANY
				&& !StringUtils.hasText(cmd.getBuyerTaxNo())) {
			throw new BizException(FinErrors.INV_001, "企业抬头必须填写购方税号");
		}
		if (cmd.getAmountWithTax() == null || cmd.getAmountWithTax().signum() <= 0) {
			throw new BizException(FinErrors.INV_001, "价税合计必须大于 0");
		}
		// TODO(跨模块): 调 fci-order 校验订单实付金额与 amountWithTax 一致、且未开过票
		Invoice invoice = new Invoice();
		invoice.setInvoiceNo("INV" + LocalDateTime.now().format(NO_FMT) + System.currentTimeMillis() % 1000);
		invoice.setOrderId(cmd.getOrderId());
		invoice.setMemberId(cmd.getMemberId() == null ? 0L : cmd.getMemberId());
		invoice.setTitleType(cmd.getTitleType());
		invoice.setBuyerName(cmd.getBuyerName());
		invoice.setBuyerTaxNo(cmd.getBuyerTaxNo());
		invoice.setBuyerPhone(cmd.getBuyerPhone());
		invoice.setBuyerEmail(cmd.getBuyerEmail());
		invoice.setInvoiceType(cmd.getInvoiceType());
		invoice.setAmountWithTax(cmd.getAmountWithTax());
		BigDecimal rate = cmd.getTaxRate() == null ? BigDecimal.ZERO : cmd.getTaxRate();
		invoice.setTaxRate(rate);
		invoice.setTaxAmount(calcTax(cmd.getAmountWithTax(), rate));
		invoice.setItemJson(cmd.getItemJson());
		invoice.setApplyTime(LocalDateTime.now());
		invoice.setIssueStatus(FinConstants.INVOICE_APPLYING);
		invoice.setOperatorEmpId(OperatorContext.currentEmpId());
		invoice.setRemark(cmd.getRemark());
		invoiceMapper.insert(invoice);
		return toVO(invoice);
	}

	@Override
	public InvoiceVO getById(Long invoiceId) {
		return toVO(require(invoiceId));
	}

	@Override
	public PageResult<InvoiceVO> page(InvoiceQuery query) {
		Page<Invoice> page = invoiceMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()),
				Wrappers.<Invoice>lambdaQuery()
					.eq(query.getOrderId() != null, Invoice::getOrderId, query.getOrderId())
					.eq(query.getMemberId() != null, Invoice::getMemberId, query.getMemberId())
					.eq(query.getIssueStatus() != null, Invoice::getIssueStatus, query.getIssueStatus())
					.orderByDesc(Invoice::getId));
		List<InvoiceVO> records = page.getRecords().stream().map(this::toVO).toList();
		return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
	}

	@Override
	public InvoiceVO issue(Long invoiceId, InvoiceIssueCmd cmd) {
		Invoice invoice = require(invoiceId);
		if (invoice.getIssueStatus() != FinConstants.INVOICE_APPLYING) {
			throw new BizException(FinErrors.INV_002, FinErrors.INVOICE_STATE_ERROR);
		}
		if (cmd.getIssueStatus() == null
				|| (cmd.getIssueStatus() != FinConstants.INVOICE_ISSUED
						&& cmd.getIssueStatus() != FinConstants.INVOICE_FAILED)) {
			throw new BizException(FinErrors.INV_001, "回填状态仅支持 1-已开具 / 2-开具失败");
		}
		Invoice update = new Invoice();
		update.setId(invoiceId);
		update.setIssueStatus(cmd.getIssueStatus());
		update.setTaxInvoiceNo(cmd.getTaxInvoiceNo());
		update.setIssueTime(cmd.getIssueTime() == null ? LocalDateTime.now() : cmd.getIssueTime());
		update.setPdfUrl(cmd.getPdfUrl());
		update.setRemark(cmd.getRemark());
		invoiceMapper.updateById(update);
		return toVO(require(invoiceId));
	}

	@Override
	public InvoiceVO redFlush(Long invoiceId, InvoiceRedCmd cmd) {
		Invoice invoice = require(invoiceId);
		if (invoice.getIssueStatus() != FinConstants.INVOICE_ISSUED) {
			throw new BizException(FinErrors.INV_002, FinErrors.INVOICE_STATE_ERROR);
		}
		Invoice update = new Invoice();
		update.setId(invoiceId);
		update.setIssueStatus(FinConstants.INVOICE_RED);
		update.setRedInvoiceNo(cmd.getRedInvoiceNo());
		update.setRemark(cmd.getReason());
		invoiceMapper.updateById(update);
		return toVO(require(invoiceId));
	}

	@Override
	public InvoiceVO voidInvoice(Long invoiceId) {
		Invoice invoice = require(invoiceId);
		if (invoice.getIssueStatus() != FinConstants.INVOICE_APPLYING
				&& invoice.getIssueStatus() != FinConstants.INVOICE_FAILED) {
			throw new BizException(FinErrors.INV_002, FinErrors.INVOICE_STATE_ERROR);
		}
		invoiceMapper.update(null, Wrappers.<Invoice>lambdaUpdate()
			.eq(Invoice::getId, invoiceId)
			.set(Invoice::getIssueStatus, FinConstants.INVOICE_VOID));
		return toVO(require(invoiceId));
	}

	private Invoice require(Long invoiceId) {
		Invoice invoice = invoiceId == null ? null : invoiceMapper.selectById(invoiceId);
		if (invoice == null) {
			throw new BizException(FinErrors.INV_001, "发票记录不存在");
		}
		return invoice;
	}

	/**
	 * 价税合计口径：税额 = 含税金额 - 含税金额/(1+税率)。
	 */
	private BigDecimal calcTax(BigDecimal amountWithTax, BigDecimal rate) {
		if (rate == null || rate.signum() == 0) {
			return BigDecimal.ZERO;
		}
		BigDecimal net = amountWithTax.divide(BigDecimal.ONE.add(rate), 2, RoundingMode.HALF_UP);
		return amountWithTax.subtract(net);
	}

	private InvoiceVO toVO(Invoice invoice) {
		InvoiceVO vo = new InvoiceVO();
		vo.setId(invoice.getId());
		vo.setInvoiceNo(invoice.getInvoiceNo());
		vo.setTaxInvoiceNo(invoice.getTaxInvoiceNo());
		vo.setOrderId(invoice.getOrderId());
		vo.setMemberId(invoice.getMemberId());
		vo.setTitleType(invoice.getTitleType());
		vo.setBuyerName(invoice.getBuyerName());
		vo.setBuyerTaxNo(invoice.getBuyerTaxNo());
		vo.setInvoiceType(invoice.getInvoiceType());
		vo.setAmountWithTax(invoice.getAmountWithTax());
		vo.setTaxRate(invoice.getTaxRate());
		vo.setTaxAmount(invoice.getTaxAmount());
		vo.setApplyTime(invoice.getApplyTime());
		vo.setIssueTime(invoice.getIssueTime());
		vo.setIssueStatus(invoice.getIssueStatus());
		vo.setRedInvoiceNo(invoice.getRedInvoiceNo());
		vo.setPdfUrl(invoice.getPdfUrl());
		vo.setRemark(invoice.getRemark());
		return vo;
	}

}
