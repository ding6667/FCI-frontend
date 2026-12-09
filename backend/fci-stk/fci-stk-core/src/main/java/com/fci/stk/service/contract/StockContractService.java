package com.fci.stk.service.contract;

import com.fci.stk.dto.LockResult;
import com.fci.stk.dto.WasteRecordSaveCmd;

import java.math.BigDecimal;
import java.util.List;

/**
 * 库存契约服务：接口契约文档《架构图与接口设计》§2.3 InventoryService 方法级契约
 * （BR-03 防超卖、BR-11 近效期优先、BR-16 锁定超时释放）。
 *
 * <p>
 * 调用方：OrderService（订单域）、CashierController（收银）、PUR 验收入库；
 * 跨模块部分以 TODO 占位标注。
 * </p>
 *
 * @author fci
 */
public interface StockContractService {

	/**
	 * 按订单锁定库存：按剩余效期升序跨批次分摊锁定（BR-03/BR-11），
	 * 写 t_inventory_lock（计划释放 T+10min，BR-16）与 t_inventory_log(type=3)。
	 * @return 逐批锁定结果
	 */
	List<LockResult> lockInventory(Long skuId, Long storeId, BigDecimal quantity, Long orderId, String orderNo);

	/**
	 * 扣减库存（订单已支付）：锁定记录 status→1-已扣减，批次 locked/sold 结转，
	 * t_inventory shelf_qty−qty、frozen_qty−qty，写 t_inventory_log(type=2)。
	 */
	void deductInventory(Long orderId, String orderNo);

	/**
	 * 按订单整单释放（取消或超时）：锁定记录 status→2-已释放，
	 * 批次 locked 回落、available 回升，写 t_inventory_log(type=4)。
	 * @return 释放的锁定记录行数
	 */
	int releaseByOrder(Long orderId, String reason);

	/**
	 * 渠道可售量计算（BR-10）：(shelf_qty − frozen_qty − safety_qty) × 渠道分配比例，
	 * 渠道分配比例配置依赖 OMP 渠道数据，TODO 占位（当前比例恒为 1）。
	 */
	BigDecimal calcSellable(Long skuId, Long storeId, String channel);

	/**
	 * 报损与转制入账（BR-05/BR-07/BR-14）：审批单须已通过（对接 employee 审批中心为
	 * TODO 占位，当前校验 approvalId 非空），扣减批次与库存，写 t_inventory_log(type=7)。
	 */
	Long recordWaste(WasteRecordSaveCmd cmd);

	/**
	 * 验收合格行生成批次（fci-pur 跨域入口，批次号规则＝B+yyMMdd+SKU+序号，≤18 位）。
	 */
	com.fci.stk.api.BatchSummaryVO createBatchForReceipt(com.fci.stk.api.BatchCreateCmd cmd);

	/**
	 * 批次入库并写库存流水 type=1（fci-pur 跨域入口）：批次 available/in_qty 增加，
	 * t_inventory warehouse/shelf 增加。
	 */
	void stockInFromReceipt(com.fci.stk.api.StockAdjustCmd cmd);

}