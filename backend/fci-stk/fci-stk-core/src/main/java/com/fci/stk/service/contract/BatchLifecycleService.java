package com.fci.stk.service.contract;

import com.fci.stk.api.BatchSummaryVO;

import java.util.List;

/**
 * 批次生命周期契约：接口契约文档《架构图与接口设计》§2.3 BatchService 方法级契约
 * （BR-05 阶梯折价、BR-11 近效期优先、BR-12 批次追溯、BR-13 临期阈值）。
 *
 * @author fci
 */
public interface BatchLifecycleService {

	/**
	 * 按 SKU×门店列出在库批次（剩余效期升序 + 同效期 FIFO，BR-11）。
	 */
	List<BatchSummaryVO> listByExpiry(Long skuId, Long storeId);

	/**
	 * 临期批次扫描（剩余效期 ≤ 品类阈值；阈值配置依赖 ART 商品域，TODO 占位，默认 3 天）。
	 */
	List<BatchSummaryVO> scanNearExpiry(Long storeId);

	/**
	 * 日终任务：批量刷新全部在库批次的 remaining_days 与 near_expiry_flag（BR-13）。
	 * @return 刷新批次行数
	 */
	int refreshRemainingDays();

	/**
	 * 批次正/反向追溯（BR-12）：本地批次 + fci-pur 反查验收单、采购单、供应商摘要。
	 */
	com.fci.stk.dto.BatchTraceVO traceBatch(String batchNo);

	/**
	 * 批次关联订单清单（召回用，BR-12）。
	 */
	List<Long> listAffectedOrders(String batchNo);

	/**
	 * 批次停售（status→3-停售），触发渠道下架为 TODO 占位（BR-05）。
	 */
	void markStopSale(String batchNo, String reason);

}