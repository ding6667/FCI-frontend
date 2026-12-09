package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 调拨单视图（单头+明细）。
 *
 * @author fci
 */
@Data
@Schema(description = "调拨单视图")
public class TransferOrderVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "调拨单ID")
	private Long id;

	@Schema(description = "调拨单号")
	private String transferNo;

	@Schema(description = "调出门店")
	private Long fromStoreId;

	@Schema(description = "调入门店")
	private Long toStoreId;

	@Schema(description = "类型：1-店间调拨 2-仓到店 3-退仓 4-果切转制领用")
	private Byte transferType;

	@Schema(description = "申请原因")
	private String applyReason;

	@Schema(description = "申请人")
	private Long applyEmpId;

	@Schema(description = "审批单（BR-07 额度制）")
	private Long approvalId;

	@Schema(description = "申请总量")
	private BigDecimal totalApplyQty;

	@Schema(description = "实发量")
	private BigDecimal totalOutQty;

	@Schema(description = "实收量")
	private BigDecimal totalInQty;

	@Schema(description = "差异量（运损短少）")
	private BigDecimal diffQty;

	@Schema(description = "承运方式/自提")
	private String carrier;

	@Schema(description = "出库时间")
	private Instant outTime;

	@Schema(description = "入库时间")
	private Instant inTime;

	@Schema(description = "效期约束：调入后须在到期前售完")
	private Instant deadline;

	@Schema(description = "状态：0-草稿 1-审批中 2-待出库 3-在途 4-已入库 5-差异处理中 6-已关闭 7-已驳回")
	private Byte status;

	@Schema(description = "创建时间")
	private Instant createTime;

	@Schema(description = "更新时间")
	private Instant updateTime;

	@Schema(description = "调拨明细列表")
	private List<TransferItemVO> items;

}