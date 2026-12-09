package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * 盘点单视图（单头+明细）。
 *
 * @author fci
 */
@Data
@Schema(description = "盘点单视图")
public class StocktakeVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "盘点单ID")
	private Long id;

	@Schema(description = "盘点单号")
	private String stocktakeNo;

	@Schema(description = "门店ID")
	private Long storeId;

	@Schema(description = "类型：1-全盘 2-循环盘 3-临期抽盘 4-交接班盘")
	private Byte stocktakeType;

	@Schema(description = "盘点范围（JSON）")
	private String scopeJson;

	@Schema(description = "计划盘点日期")
	private LocalDate planDate;

	@Schema(description = "开始时间")
	private Instant startTime;

	@Schema(description = "结束时间")
	private Instant endTime;

	@Schema(description = "差异行数")
	private Integer diffCount;

	@Schema(description = "差异金额")
	private BigDecimal diffAmount;

	@Schema(description = "盘点人")
	private Long operatorEmpId;

	@Schema(description = "复盘/监盘人")
	private Long checkerEmpId;

	@Schema(description = "差异调整审批（BR-07）")
	private Long approvalId;

	@Schema(description = "状态：0-待盘 1-盘点中 2-差异待审 3-已完成 4-已作废")
	private Byte status;

	@Schema(description = "创建时间")
	private Instant createTime;

	@Schema(description = "更新时间")
	private Instant updateTime;

	@Schema(description = "盘点明细列表")
	private List<StocktakeItemVO> items;

}