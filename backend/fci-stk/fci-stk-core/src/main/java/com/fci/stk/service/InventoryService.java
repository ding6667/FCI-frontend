package com.fci.stk.service;

import com.fci.stk.dto.InventorySaveCmd;
import com.fci.stk.dto.InventoryVO;

import java.util.List;

/**
 * 库存汇总服务（SKU×门店），契约见 docs/sql/04_STK_储鲜与损耗管控.sql。
 *
 * @author fci
 */
public interface InventoryService {

	/**
	 * 初始化库存汇总（SKU×门店唯一）。
	 * @param cmd 汇总信息
	 * @return 新汇总ID
	 */
	Long create(InventorySaveCmd cmd);

	/**
	 * 按ID查询库存汇总。
	 * @param id 汇总ID
	 * @return 汇总视图
	 */
	InventoryVO getById(Long id);

	/**
	 * 按SKU与门店查询库存汇总。
	 * @param skuId SKU ID
	 * @param storeId 门店ID
	 * @return 汇总视图，不存在返回 null
	 */
	InventoryVO getBySkuAndStore(Long skuId, Long storeId);

	/**
	 * 按门店查询库存汇总列表。
	 * @param storeId 门店ID
	 * @return 汇总列表
	 */
	List<InventoryVO> listByStore(Long storeId);

}