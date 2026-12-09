package com.fci.pur.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 采购订单创建入参（REQ-SCM-003、BR-07 授权额度、BR-09 供应商资质）。
 *
 * @author fci
 */
@Data
@Schema(description = "采购订单创建入参")
public class PoCreateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotBlank(message = "供应商编码不能为空")
	@Schema(description = "供应商编码（须合作中且资质未过期）", example = "SUP-0001")
	private String supplierCode;

	@NotNull(message = "收货门店不能为空")
	@Schema(description = "收货门店/仓ID（门店域，校验为 TODO 占位）", example = "1")
	private Long storeId;

	@NotNull(message = "采购类型不能为空")
	@Schema(description = "采购类型：1-中心仓集采 2-门店直采 3-临期补采 4-果切转制领料", example = "1")
	private Byte orderType;

	@Schema(description = "补货建议依据：安全库存/季节销量/缺货回补", example = "安全库存")
	private String suggestSource;

	@NotNull(message = "要求到货日期不能为空")
	@Schema(description = "要求到货日期 yyyy-MM-dd", example = "2026-12-09")
	private LocalDate expectArriveDate;

	@Schema(description = "到货时间窗，如 05:00-07:00", example = "05:00-07:00")
	private String arriveWindow;

	@Schema(description = "运费", example = "0.00")
	private BigDecimal freightAmount;

	@Schema(description = "超额审批单ID（BR-07，直连 employee 审批中心为 TODO 占位）", example = "9001")
	private Long approvalId;

	@NotEmpty(message = "采购明细不能为空")
	@Valid
	@Schema(description = "采购明细行")
	private List<PoItemCmd> items;

}