package com.fci.pur.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 到货验收提交入参（REQ-SCM-005、BR-09 索证、UC-PUR-005）。
 *
 * <p>
 * 验收流程：索证校验（BR-09）→ 过磅定级（BR-08）→ 生成验收单与明细 →
 * 合格行生成 STK 批次（t_batch）并写库存流水（type=1）→ 回写采购单到货量。
 * </p>
 */
@Data
@Schema(description = "到货验收提交入参")
public class ReceiptCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "关联采购单ID，无单收货为空", example = "1")
	private Long poId;

	@NotNull(message = "供应商ID不能为空")
	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@NotNull(message = "收货门店不能为空")
	@Schema(description = "收货门店/仓ID（门店域，校验为 TODO 占位）", example = "1")
	private Long storeId;

	@NotNull(message = "到货时间不能为空")
	@Schema(description = "到货时间", example = "2026-12-09T05:30:00Z")
	private Instant arriveTime;

	@Schema(description = "车牌号，冷链追溯", example = "川A12345")
	private String vehicleNo;

	@Schema(description = "到货实测温度℃（冷链果品）", example = "4.5")
	private BigDecimal coldChainTemp;

	@Schema(description = "总皮重 kg（BR-02）", example = "20.000")
	private BigDecimal totalTareWeight;

	@NotNull(message = "验收明细不能为空")
	@Valid
	@Schema(description = "验收定级明细行")
	private List<ReceiptItemCmd> items;

}