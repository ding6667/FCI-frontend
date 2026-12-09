package com.fci.stk.service;

import com.fci.stk.dto.BatchSaveCmd;
import com.fci.stk.dto.BatchVO;

import java.util.List;

/**
 * 库存批次服务，契约见 docs/sql/04_STK_储鲜与损耗管控.sql。
 *
 * @author fci
 */
public interface BatchService {

	/**
	 * 新增入库批次，可售量初始＝入库量，剩余效期按到期日折算。
	 * @param cmd 批次信息
	 * @return 新批次ID
	 */
	Long create(BatchSaveCmd cmd);

	/**
	 * 按ID查询批次详情。
	 * @param id 批次ID
	 * @return 批次视图
	 */
	BatchVO getById(Long id);

	/**
	 * 按门店查询批次台账，按到期日升序（效期优先出库）。
	 * @param storeId 门店ID
	 * @return 批次列表
	 */
	List<BatchVO> listByStore(Long storeId);

	/**
	 * 按门店与SKU查询批次。
	 * @param skuId SKU ID
	 * @param storeId 门店ID
	 * @return 批次列表
	 */
	List<BatchVO> listBySkuAndStore(Long skuId, Long storeId);

}