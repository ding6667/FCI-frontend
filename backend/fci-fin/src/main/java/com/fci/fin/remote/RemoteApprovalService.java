package com.fci.fin.remote;

import com.fci.common.api.ApiResult;
import com.fci.fin.remote.dto.ApprovalSubmitDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 【TODO-跨模块】FIN 依赖员工域审批中心（fci-employee 已提供 POST /approvals）。
 *
 * <p>用于：成本涨跌幅超阈值（BR-14）的调价审批。字段以员工域 ApprovalSubmitCmd 为准，
 * 接入时按真实字段对齐。</p>
 *
 * @author 韩德沛 2400580417
 */
@FeignClient(contextId = "remoteApprovalServiceFin", name = "fci-employee", path = "")
public interface RemoteApprovalService {

	/**
	 * TODO(员工域): 提交审批单，返回审批单号；通过后成本记录 approval_id 回填。
	 */
	@PostMapping("/approvals")
	ApiResult<String> submitApproval(@RequestBody ApprovalSubmitDTO dto);

}
