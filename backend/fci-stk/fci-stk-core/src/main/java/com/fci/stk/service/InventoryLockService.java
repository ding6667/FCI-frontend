package com.fci.stk.service;

import com.fci.stk.dto.InventoryLockSaveCmd;
import com.fci.stk.dto.InventoryLockVO;

import java.util.List;

/**
 * 库存锁定服务，契约见 docs/sql/04_STK_储鲜与损耗管控.sql（BR-11/BR-16）。
 *
 * @author fci
 */
public interface InventoryLockService {

	/**
	 * 创建库存锁定：校验批次可用量并同步扣减可售量、增加锁定量。
	 * @param cmd 锁定信息
	 * @return 新锁定记录ID
	 */
	Long create(InventoryLockSaveCmd cmd);

	/**
	 * 按ID查询锁定记录。
	 * @param id 锁定记录ID
	 * @return 锁定视图
	 */
	InventoryLockVO getById(Long id);

	/**
	 * 按批次查询锁定记录。
	 * @param batchId 批次ID
	 * @return 锁定列表
	 */
	List<InventoryLockVO> listByBatch(Long batchId);

	/**
	 * 按门店与状态查询锁定记录。
	 * @param storeId 门店ID
	 * @param status 状态：0-锁定中 1-已扣减 2-已释放 3-部分扣减
	 * @return 锁定列表
	 */
	List<InventoryLockVO> listByStoreAndStatus(Long storeId, Byte status);

}