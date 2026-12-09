package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 调拨单保存入参（单头+明细）。
 *
 * @author fci
 */
@Data
@Schema(description = "调拨单保存入参")
public class TransferOrderSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotBlank(message = "调拨单号不能为空")
	@Schema(description = "调拨单号", example = "TR2026120700001")
	private String transferNo;

	@NotNull(message = "调出门店不能为空")
	@Schema(description = "调出门店", example = "1")
	private Long fromStoreId;

	@NotNull(message = "调入门店不能为空")
	@Schema(description = "调入门店", example = "2")
	private Long toStoreId;

	@Schema(description = "类型：1-店间调拨 2-仓到店 3-退仓 4-果切转制领用", example = "1")
	private Byte transferType;

	@Schema(description = "申请原因：缺货/临期消化/陈列调整")
	private String applyReason;

	@NotNull(message = "申请人不能为空")
	@Schema(description = "申请人", example = "1")
	private Long applyEmpId;

	@NotEmpty(message = "调拨明细不能为空")
	@Valid
	@Schema(description = "调拨明细（按批次）")
	private List<TransferItemCmd> items;

}