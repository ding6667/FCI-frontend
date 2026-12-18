package com.fci.employee.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 审批裁决结果，value 与 t_approval_record.approve_result 取值一致（design.md §1.3.2）。
 *
 * @author fci
 */
@Getter
@RequiredArgsConstructor
public enum ApprovalResult {

	/**
	 * 通过
	 */
	PASS(1, "通过"),

	/**
	 * 驳回
	 */
	REJECT(2, "驳回");

	private final int value;

	private final String desc;

}