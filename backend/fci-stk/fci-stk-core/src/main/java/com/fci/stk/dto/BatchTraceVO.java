package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * 批次追溯出参（BR-12：采购单→批次→订单→售后 正反向链路）。
 *
 * <p>
 * 上游单据为 fci-pur 摘要字段，下游锁定订单为 t_inventory_lock 关联清单。
 * </p>
 *
 * @author fci
 */
@Data
@Schema(description = "批次追溯出参")
public class BatchTraceVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "批次ID", example = "1001")
	private Long batchId;

	@Schema(description = "批次号", example = "B20261209-101-S01-001")
	private String batchNo;

	@Schema(description = "SKU ID", example = "101")
	private Long skuId;

	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Schema(description = "供应商摘要（fci-pur）", example = "{\"supplierCode\":\"SUP-0001\"}")
	private Map<String, Object> supplier;

	@Schema(description = "验收单摘要（fci-pur）", example = "{\"receiptNo\":\"GR20261209001\"}")
	private Map<String, Object> receipt;

	@Schema(description = "采购单摘要（fci-pur）", example = "{\"poNo\":\"PO20261208001\"}")
	private Map<String, Object> purchaseOrder;

	@Schema(description = "下游关联订单ID清单", example = "[5001, 5002]")
	private java.util.List<Long> affectedOrderIds;

	@Schema(description = "当前状态：0-在库 1-临期 2-折价中 3-停售 4-已清 5-已报损", example = "0")
	private Byte status;

}