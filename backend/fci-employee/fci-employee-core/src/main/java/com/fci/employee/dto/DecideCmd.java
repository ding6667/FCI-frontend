package com.fci.employee.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 审批裁决入参（design.md §2.2 C-SVC-APR@1）。审批人由 Controller 取登录人，不在请求体携带。
 *
 * @author fci
 */
@Data
@Schema(description = "审批裁决请求体")
public class DecideCmd {

	@NotNull(message = "裁决结果必填")
	@Schema(description = "裁决结果：PASS=通过，REJECT=驳回", example = "PASS")
	private ApprovalResult result;

	/**
	 * 审批意见，驳回时必填
	 */
	@Size(max = 255, message = "审批意见长度不能超过255")
	@Schema(description = "审批意见，驳回时必填", example = "同意本次折价")
	private String remark;

	@AssertTrue(message = "驳回时必须填写审批意见")
	@JsonIgnore
	public boolean isRemarkValid() {
		return result != ApprovalResult.REJECT || (remark != null && !remark.isBlank());
	}

}