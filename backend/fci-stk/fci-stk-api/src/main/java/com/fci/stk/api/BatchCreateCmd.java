package com.fci.stk.api;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 批次创建入参（PUR 验收合格行生成批次，BR-12 批次绑定供应商）。
 *
 * @author fci
 */
@Data
@Schema(description = "批次创建入参")
public class BatchCreateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID", example = "101")
	private Long skuId;

	@NotNull(message = "门店ID不能为空")
	@Schema(description = "入库门店/仓ID", example = "1")
	private Long storeId;

	@Schema(description = "来源验收单ID（PUR t_goods_receipt）", example = "1")
	private Long receiptId;

	@Schema(description = "来源采购单ID（PUR t_purchase_order）", example = "1")
	private Long poId;

	@NotNull(message = "供应商ID不能为空")
	@Schema(description = "供应商ID（BR-12 批次绑定）", example = "1")
	private Long supplierId;

	@Schema(description = "等级快照：A/B/C", example = "A")
	private String grade;

	@NotNull(message = "入库量不能为空")
	@Schema(description = "入库量 kg", example = "200.000")
	private BigDecimal inQty;

	@Schema(description = "生产/采摘日期 yyyy-MM-dd", example = "2026-12-07")
	private LocalDate productionDate;

	@NotNull(message = "到期日不能为空")
	@Schema(description = "到期日 yyyy-MM-dd", example = "2026-12-14")
	private LocalDate expireDate;

	@Schema(description = "批次成本（毛利与赔付计算依据）", example = "12.50")
	private BigDecimal costPrice;

	@Schema(description = "当前陈列位ID，可空", example = "1")
	private Long shelfPositionId;

}