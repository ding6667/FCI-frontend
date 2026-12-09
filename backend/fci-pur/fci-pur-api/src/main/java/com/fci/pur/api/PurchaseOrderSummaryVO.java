package com.fci.pur.api;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 采购单摘要（STK 批次追溯 po_id 反查用）。
 *
 * @author fci
 */
@Data
@Schema(description = "采购单摘要")
public class PurchaseOrderSummaryVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "采购单ID", example = "1")
	private Long id;

	@Schema(description = "采购单号", example = "PO20261208001")
	private String poNo;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "收货门店/仓ID", example = "1")
	private Long storeId;

	@Schema(description = "要求到货日期 yyyy-MM-dd", example = "2026-12-09")
	private String expectArriveDate;

	@Schema(description = "状态：0-草稿 1-待审批 2-已下达 3-部分到货 4-已完成 5-已关闭 6-已作废", example = "2")
	private Byte status;

	@Schema(description = "含税总额", example = "12680.00")
	private BigDecimal totalAmount;

}