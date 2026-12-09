package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 审批提交入参（design.md §2.2 C-SVC-APR@1）。
 *
 * @author fci
 */
@Data
@Schema(description = "审批提交请求体")
public class ApprovalSubmitCmd {

	/**
	 * 业务类型：PRICE/WASTE/REFUND/RETURN/WEIGHT/TRANSFER/PURCHASE/EXPIRY/INVOICE
	 */
	@NotBlank(message = "业务类型必填")
	@Schema(description = "业务类型：PRICE/WASTE/REFUND/RETURN/WEIGHT/TRANSFER/PURCHASE/EXPIRY/INVOICE",
			example = "PRICE")
	private String bizType;

	@NotNull(message = "业务单据ID必填")
	@Schema(description = "业务单据ID", example = "90001")
	private Long bizId;

	@Schema(description = "业务单号", example = "BATCH-20261120-01")
	private String bizNo;

	@NotNull(message = "申请人必填")
	@Schema(description = "申请人员工ID", example = "8")
	private Long applyEmpId;

	@NotNull(message = "申请金额必填")
	@DecimalMin(value = "0", message = "申请金额不能小于0")
	@Schema(description = "申请金额", example = "320.00")
	private BigDecimal applyAmount;

	/**
	 * 业务快照原文
	 */
	@NotBlank(message = "业务快照必填")
	@Schema(description = "业务快照原文（JSON）",
			example = "{\"batchNo\":\"BATCH-20261120-01\",\"goodsName\":\"红颜草莓 500g\",\"oldPrice\":39.9,\"newPrice\":19.9,\"reason\":\"临期 2 天，申请折价\"}")
	private String snapshotJson;

}