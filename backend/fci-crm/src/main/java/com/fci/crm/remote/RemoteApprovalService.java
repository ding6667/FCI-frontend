package com.fci.crm.remote;

import com.fci.common.api.ApiResult;
import com.fci.crm.remote.dto.ApprovalSubmitDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 【TODO-跨模块】CRM 依赖员工域审批中心（fci-employee 已提供 POST /approvals）。
 *
 * <p>用于：① 大额积分人工调整；② 批量发券审批；③ 触达预算超限审批。
 * 员工域现有契约见 fci-employee 的 ApprovalController，字段以其 ApprovalSubmitCmd 为准，
 * 本接口字段是最小交集，接入时按真实字段对齐。</p>
 *
 * @author 韩德沛 2400580417
 */
@FeignClient(contextId = "remoteApprovalService", name = "fci-employee", path = "")
public interface RemoteApprovalService {

	/**
	 * TODO(员工域): 提交审批单，返回审批单号；通过前业务单据保持草稿/待执行。
	 */
	@PostMapping("/approvals")
	ApiResult<String> submitApproval(@RequestBody ApprovalSubmitDTO dto);

}
