package com.fci.stk.service;

import com.fci.stk.dto.StocktakeSaveCmd;
import com.fci.stk.dto.StocktakeVO;

import java.util.List;

/**
 * 盘点单服务（单头+明细），契约见 docs/sql/04_STK_储鲜与损耗管控.sql（BR-07）。
 *
 * @author fci
 */
public interface StocktakeService {

	/**
	 * 创建盘点单（单头+明细），差异量＝实盘-账面，差异金额按批次成本折算。
	 * @param cmd 盘点单信息
	 * @return 新盘点单ID
	 */
	Long create(StocktakeSaveCmd cmd);

	/**
	 * 按ID查询盘点单详情，含明细。
	 * @param id 盘点单ID
	 * @return 盘点单视图
	 */
	StocktakeVO getById(Long id);

	/**
	 * 按门店查询盘点单列表。
	 * @param storeId 门店ID
	 * @return 盘点单列表
	 */
	List<StocktakeVO> listByStore(Long storeId);

	/**
	 * 按状态查询盘点单列表。
	 * @param status 状态：0-待盘 1-盘点中 2-差异待审 3-已完成 4-已作废
	 * @return 盘点单列表
	 */
	List<StocktakeVO> listByStatus(Byte status);

}