package com.fci.employee.service;

import com.fci.employee.dto.ApprovalQuery;
import com.fci.employee.dto.ApprovalResult;
import com.fci.employee.dto.ApprovalSubmitCmd;
import com.fci.employee.dto.ApprovalVO;
import com.fci.employee.dto.PageData;

/**
 * 敏感操作审批服务，对应设计契约 C-SVC-APR@1。
 *
 * @author fci
 */
public interface ApprovalService {

	/**
	 * 提交审批。同 bizType+bizId 已存在待审单时幂等返回原单号；额度内自动通过。
	 * @param cmd 提交入参
	 * @return 审批单号
	 */
	String submit(ApprovalSubmitCmd cmd);

	/**
	 * 裁决审批单，仅允许从待审状态一次性流转；重复裁决幂等返回。
	 * @param approvalNo 审批单号
	 * @param result 裁决结果
	 * @param remark 审批意见，驳回时必填
	 * @param approverEmpId 裁决人员工ID
	 */
	void decide(String approvalNo, ApprovalResult result, String remark, Long approverEmpId);

	/**
	 * 只读校验：该业务单据是否已审批通过。
	 * @param bizType 业务类型
	 * @param bizId 业务单据ID
	 * @return 是否已通过
	 */
	boolean checkApproved(String bizType, Long bizId);

	/**
	 * 审批单分页查询
	 * @param query 查询条件
	 * @return 分页结果
	 */
	PageData<ApprovalVO> pageApprovals(ApprovalQuery query);

}