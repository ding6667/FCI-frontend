package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 审批分页查询入参（design.md §2.2 C-SVC-APR@1）。
 *
 * @author fci
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "审批单分页查询条件")
public class ApprovalQuery extends PageQuery {

	@Schema(description = "业务类型", example = "PRICE")
	private String bizType;

	@Schema(description = "审批结果：0=待审批，1=通过，2=驳回", example = "0")
	private Integer approveResult;

	@Schema(description = "审批人员工ID", example = "1")
	private Long approverEmpId;

	@Schema(description = "申请人员工ID", example = "8")
	private Long applyEmpId;

	@Schema(description = "业务单号", example = "BATCH-20261120-01")
	private String bizNo;

}