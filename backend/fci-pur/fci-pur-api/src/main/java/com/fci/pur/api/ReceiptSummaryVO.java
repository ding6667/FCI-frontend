package com.fci.pur.api;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 到货验收单摘要（STK 批次追溯 receipt_id 反查用，含定级明细）。
 *
 * @author fci
 */
@Data
@Schema(description = "验收单摘要")
public class ReceiptSummaryVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "验收单ID", example = "1")
	private Long id;

	@Schema(description = "验收单号", example = "GR20261208001")
	private String receiptNo;

	@Schema(description = "关联采购单ID，无单收货为空", example = "1")
	private Long poId;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "收货门店/仓ID", example = "1")
	private Long storeId;

	@Schema(description = "索证校验结果：0-未校验 1-齐全 2-缺失", example = "1")
	private Byte certCheckStatus;

	@Schema(description = "状态：0-待验收 1-合格入库 2-部分拒收 3-整批拒收", example = "1")
	private Byte status;

	@Schema(description = "总净重kg", example = "500.000")
	private BigDecimal totalNetWeight;

	@Schema(description = "验收定级明细", example = "[]")
	private List<ReceiptItemSummaryVO> items;

}