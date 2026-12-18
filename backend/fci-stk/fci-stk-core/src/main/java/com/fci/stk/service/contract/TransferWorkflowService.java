package com.fci.stk.service.contract;

import com.fci.stk.dto.TransferApplyCmd;

/**
 * 调拨工作流契约：接口契约文档《架构图与接口设计》§2.3 TransferService 方法级契约
 * （BR-07 额度审批、BR-10 可调量、BR-11 效期约束、BR-12 单据追溯）。
 *
 * <p>
 * 状态机：1-审批中 → 2-待出库 → 3-在途 → 4-已入库 / 5-差异处理中 → 6-已关闭；7-已驳回。
 * </p>
 *
 * @author fci
 */
public interface TransferWorkflowService {

	/**
	 * 发起调拨申请（TRF_001 可调量不足、TRF_002 效期不允许调拨），status=1-审批中。
	 * @return 调拨单号
	 */
	String applyTransfer(TransferApplyCmd cmd);

	/**
	 * 审批（TRF_003 超出审批额度；额度接口对接 employee 审批中心为 TODO 占位）：
	 * pass=true → 2-待出库，pass=false → 7-已驳回。
	 */
	void approve(String transferNo, Long approverEmpId, boolean pass);

	/**
	 * 出库发运（TRF_004 状态不允许）：扣调出店批次可用量，写 t_inventory_log(type=6)，
	 * status→3-在途。
	 */
	void ship(String transferNo);

	/**
	 * 收货入库（TRF_005 实收超实发）：调入店生成/增加批次并写 t_inventory_log(type=5)，
	 * status→4-已入库；存在差异 → 5-差异处理中。
	 */
	void receive(String transferNo, java.math.BigDecimal receivedQty, String remark);

	/**
	 * 差异处理（TRF_006 差异未审批）：差异转报损或索赔，status→6-已关闭。
	 */
	void handleDiff(String transferNo, Byte handleType, String reason);

}