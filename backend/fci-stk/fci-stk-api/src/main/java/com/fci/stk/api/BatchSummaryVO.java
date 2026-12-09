package com.fci.stk.api;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 批次摘要（服务间传输对象，批次创建回执与追溯查询共用）。
 *
 * @author fci
 */
@Data
@Schema(description = "批次摘要")
public class BatchSummaryVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "批次ID", example = "1001")
	private Long id;

	@Schema(description = "批次号＝SKU+入库日期+供应商码+序号", example = "B20261208-101-S01-001")
	private String batchNo;

	@Schema(description = "SKU ID", example = "101")
	private Long skuId;

	@Schema(description = "所在门店/仓ID", example = "1")
	private Long storeId;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "等级快照", example = "A")
	private String grade;

	@Schema(description = "入库量 kg", example = "200.000")
	private BigDecimal inQty;

	@Schema(description = "可售量 kg", example = "200.000")
	private BigDecimal availableQty;

	@Schema(description = "到期日 yyyy-MM-dd", example = "2026-12-14")
	private LocalDate expireDate;

	@Schema(description = "剩余效期天数", example = "6")
	private Integer remainingDays;

	@Schema(description = "状态：0-在库 1-临期 2-折价中 3-停售 4-已清 5-已报损", example = "0")
	private Byte status;

}