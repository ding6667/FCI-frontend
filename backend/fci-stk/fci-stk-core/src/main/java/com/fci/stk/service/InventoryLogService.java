package com.fci.stk.service;

import com.fci.stk.dto.InventoryLogCmd;
import com.fci.stk.dto.InventoryLogVO;

import java.util.List;

/**
 * 库存变动流水服务（审计与BI数据源），契约见 docs/sql/04_STK_储鲜与损耗管控.sql。
 *
 * @author fci
 */
public interface InventoryLogService {

	/**
	 * 记录库存变动流水。
	 * @param cmd 流水信息
	 * @return 新流水ID
	 */
	Long create(InventoryLogCmd cmd);

	/**
	 * 按SKU查询变动流水，按发生时间倒序。
	 * @param skuId SKU ID
	 * @return 流水列表
	 */
	List<InventoryLogVO> listBySku(Long skuId);

	/**
	 * 按门店与变动类型查询流水。
	 * @param storeId 门店ID
	 * @param changeType 变动类型，可空表示不限
	 * @return 流水列表
	 */
	List<InventoryLogVO> listByStore(Long storeId, Byte changeType);

}