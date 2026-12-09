package com.fci.employee.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 审批单视图（design.md §2.2 C-REST@1 ApprovalVO 字段字典）。
 *
 * @author fci
 */
@Data
public class ApprovalVO {

	private Long id;

	private String approvalNo;

	private String bizType;

	private Long bizId;

	private String bizNo;

	private Long applyEmpId;

	private String applyEmpName;

	private BigDecimal applyAmount;

	private Integer needLevel;

	private Long approverEmpId;

	private String approverEmpName;

	private Integer approveResult;

	private LocalDateTime approveTime;

	private String approveRemark;

	private String snapshotJson;

	private LocalDateTime createTime;

}