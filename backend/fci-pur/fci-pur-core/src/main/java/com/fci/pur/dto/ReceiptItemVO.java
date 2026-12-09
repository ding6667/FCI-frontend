package com.fci.pur.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 验收定级明细行出参（含生成的批次回执）。
 *
 * @author fci
 */
@Data
@Schema(description = "验收定级明细行出参")
public class ReceiptItemVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "明细ID", example = "1")
	private Long id;

	@Schema(description = "验收单ID", example = "1")
	private Long receiptId;

	@Schema(description = "SKU ID", example = "101")
	private Long skuId;

	@Schema(description = "实测定级：A/B/C/等外", example = "A")
	private String grade;

	@Schema(description = "毛重 kg", example = "210.000")
	private BigDecimal grossWeight;

	@Schema(description = "皮重 kg", example = "10.000")
	private BigDecimal tareWeight;

	@Schema(description = "净重 kg＝毛-皮（BR-02）", example = "200.000")
	private BigDecimal netWeight;

	@Schema(description = "扣重 kg", example = "5.000")
	private BigDecimal deductionWeight;

	@Schema(description = "合格率", example = "0.9200")
	private BigDecimal qualifiedRatio;

	@Schema(description = "实结单价（扣重后）", example = "12.00")
	private BigDecimal unitPrice;

	@Schema(description = "实结金额", example = "2340.00")
	private BigDecimal amount;

	@Schema(description = "生成的批次ID（STK 库）", example = "1001")
	private Long batchId;

	@Schema(description = "批次号", example = "B20261209-101-S01-001")
	private String batchNo;

	@Schema(description = "拒收量 kg", example = "0.000")
	private BigDecimal rejectWeight;

	@Schema(description = "问题类型：腐烂/冻伤/规格不符/农残超标", example = "")
	private String issueType;

}