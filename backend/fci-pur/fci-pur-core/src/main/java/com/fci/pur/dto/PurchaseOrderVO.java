package com.fci.pur.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * 采购订单出参（含明细，REQ-SCM-003）。
 *
 * @author fci
 */
@Data
@Schema(description = "采购订单出参")
public class PurchaseOrderVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "采购单ID", example = "1")
	private Long id;

	@Schema(description = "采购单号", example = "PO20261208001")
	private String poNo;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "供应商名称", example = "都江堰猕猴桃合作社")
	private String supplierName;

	@Schema(description = "收货门店/仓ID", example = "1")
	private Long storeId;

	@Schema(description = "采购类型：1-中心仓集采 2-门店直采 3-临期补采 4-果切转制领料", example = "1")
	private Byte orderType;

	@Schema(description = "补货建议依据", example = "安全库存")
	private String suggestSource;

	@Schema(description = "要求到货日期 yyyy-MM-dd", example = "2026-12-09")
	private LocalDate expectArriveDate;

	@Schema(description = "到货时间窗", example = "05:00-07:00")
	private String arriveWindow;

	@Schema(description = "含税总额", example = "12680.00")
	private BigDecimal totalAmount;

	@Schema(description = "税额", example = "1032.00")
	private BigDecimal taxAmount;

	@Schema(description = "运费", example = "0.00")
	private BigDecimal freightAmount;

	@Schema(description = "已到货金额（回写）", example = "8400.00")
	private BigDecimal arrivedAmount;

	@Schema(description = "本单账期天数", example = "15")
	private Integer creditDays;

	@Schema(description = "超额审批单ID（employee 审批中心，TODO 占位）", example = "9001")
	private Long approvalId;

	@Schema(description = "创建人ID", example = "1001")
	private Long creatorEmpId;

	@Schema(description = "状态：0-草稿 1-待审批 2-已下达 3-部分到货 4-已完成 5-已关闭 6-已作废", example = "2")
	private Byte status;

	@Schema(description = "关闭/作废原因", example = "供应商断供")
	private String cancelReason;

	@Schema(description = "采购明细", example = "[]")
	private List<PoItemVO> items;

	@Schema(description = "创建时间", example = "2026-12-08T09:00:00Z")
	private Instant createTime;

}