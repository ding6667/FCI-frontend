package com.fci.pur.api;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 验收定级明细摘要。
 *
 * @author fci
 */
@Data
@Schema(description = "验收定级明细摘要")
public class ReceiptItemSummaryVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "明细ID", example = "1")
	private Long id;

	@Schema(description = "SKU ID", example = "101")
	private Long skuId;

	@Schema(description = "实测定级：A/B/C/等外", example = "A")
	private String grade;

	@Schema(description = "净重kg", example = "200.000")
	private BigDecimal netWeight;

	@Schema(description = "拒收量kg", example = "10.000")
	private BigDecimal rejectWeight;

	@Schema(description = "生成的批次ID（STK 库 t_batch）", example = "1001")
	private Long batchId;

}