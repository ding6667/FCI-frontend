package com.fci.pur.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 到货验收单出参（含明细，REQ-SCM-005）。
 *
 * @author fci
 */
@Data
@Schema(description = "到货验收单出参")
public class GoodsReceiptVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "验收单ID", example = "1")
	private Long id;

	@Schema(description = "验收单号", example = "GR20261209001")
	private String receiptNo;

	@Schema(description = "关联采购单ID", example = "1")
	private Long poId;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "供应商名称", example = "都江堰猕猴桃合作社")
	private String supplierName;

	@Schema(description = "收货门店/仓ID", example = "1")
	private Long storeId;

	@Schema(description = "到货时间", example = "2026-12-09T05:30:00Z")
	private Instant arriveTime;

	@Schema(description = "车牌号", example = "川A12345")
	private String vehicleNo;

	@Schema(description = "到货实测温度℃", example = "4.5")
	private BigDecimal coldChainTemp;

	@Schema(description = "总毛重 kg", example = "230.000")
	private BigDecimal totalGrossWeight;

	@Schema(description = "总皮重 kg（BR-02）", example = "20.000")
	private BigDecimal totalTareWeight;

	@Schema(description = "总净重 kg", example = "200.000")
	private BigDecimal totalNetWeight;

	@Schema(description = "验收合格金额", example = "2340.00")
	private BigDecimal totalAmount;

	@Schema(description = "索证校验结果：0-未校验 1-齐全 2-缺失（BR-09）", example = "1")
	private Byte certCheckStatus;

	@Schema(description = "状态：0-待验收 1-合格入库 2-部分拒收 3-整批拒收", example = "1")
	private Byte status;

	@Schema(description = "拒收原因", example = "腐损超阈值整批拒收")
	private String rejectReason;

	@Schema(description = "验收人ID", example = "1001")
	private Long operatorEmpId;

	@Schema(description = "超标扣重审批人ID（BR-07）", example = "1002")
	private Long approverEmpId;

	@Schema(description = "验收定级明细", example = "[]")
	private List<ReceiptItemVO> items;

	@Schema(description = "创建时间", example = "2026-12-09T06:00:00Z")
	private Instant createTime;

}