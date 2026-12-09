package com.fci.fin.service;

import com.fci.common.api.PageResult;
import com.fci.fin.dto.InvoiceDtos.InvoiceApplyCmd;
import com.fci.fin.dto.InvoiceDtos.InvoiceIssueCmd;
import com.fci.fin.dto.InvoiceDtos.InvoiceQuery;
import com.fci.fin.dto.InvoiceDtos.InvoiceRedCmd;
import com.fci.fin.dto.InvoiceDtos.InvoiceVO;

/**
 * 发票服务（开票申请 → 开具 → 红冲，TODO 对接电子发票平台）。
 */
public interface InvoiceService {

	InvoiceVO apply(InvoiceApplyCmd cmd);

	InvoiceVO getById(Long invoiceId);

	PageResult<InvoiceVO> page(InvoiceQuery query);

	InvoiceVO issue(Long invoiceId, InvoiceIssueCmd cmd);

	InvoiceVO redFlush(Long invoiceId, InvoiceRedCmd cmd);

	InvoiceVO voidInvoice(Long invoiceId);

}
