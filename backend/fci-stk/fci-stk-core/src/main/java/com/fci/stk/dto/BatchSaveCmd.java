package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 库存批次保存入参。
 *
 * @author fci
 */
@Data
@Schema(description = "库存批次保存入参")
public class BatchSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotBlank(message = "批次号不能为空")
	@Schema(description = "批次号＝SKU+入库日期+供应商码+序号", example = "B2026120700001")
	private String batchNo;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@NotNull(message = "门店ID不能为空")
	@Schema(description = "所在门店/仓", example = "1")
	private Long storeId;

	@Schema(description = "当前陈列位", example = "1")
	private Long shelfPositionId;

	@Schema(description = "来源验收单ID（跨模块，逻辑关联）", example = "1")
	private Long receiptId;

	@Schema(description = "来源采购单ID（跨模块，逻辑关联）", example = "1")
	private Long poId;

	@NotNull(message = "供应商ID不能为空")
	@Schema(description = "供应商ID（BR-12 批次绑定）", example = "1")
	private Long supplierId;

	@Schema(description = "等级快照", example = "A")
	private String grade;

	@NotNull(message = "入库量不能为空")
	@Schema(description = "入库量", example = "100.000")
	private BigDecimal inQty;

	@Schema(description = "生产日期/采摘日期 yyyy-MM-dd", example = "2026-12-05")
	private LocalDate productionDate;

	@NotNull(message = "到期日不能为空")
	@Schema(description = "到期日 yyyy-MM-dd", example = "2026-12-15")
	private LocalDate expireDate;

}