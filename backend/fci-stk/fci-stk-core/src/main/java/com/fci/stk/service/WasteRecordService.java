package com.fci.stk.service;

import com.fci.stk.dto.WasteRecordSaveCmd;
import com.fci.stk.dto.WasteRecordVO;

import java.util.List;

/**
 * 报损与转制果切记录服务，契约见 docs/sql/04_STK_储鲜与损耗管控.sql（BR-05/BR-14）。
 *
 * @author fci
 */
public interface WasteRecordService {

	/**
	 * 新增报损记录，损耗金额按批次成本折算（进入BI损耗率分子）。
	 * @param cmd 报损信息
	 * @return 新报损记录ID
	 */
	Long create(WasteRecordSaveCmd cmd);

	/**
	 * 按ID查询报损记录。
	 * @param id 报损记录ID
	 * @return 报损视图
	 */
	WasteRecordVO getById(Long id);

	/**
	 * 按门店查询报损记录，按发生时间倒序。
	 * @param storeId 门店ID
	 * @return 报损列表
	 */
	List<WasteRecordVO> listByStore(Long storeId);

	/**
	 * 按门店与类型查询报损记录。
	 * @param storeId 门店ID
	 * @param wasteType 类型：1-报损 2-折价转制果切 3-过期下架 4-运损 5-盘点损失 6-试吃
	 * @return 报损列表
	 */
	List<WasteRecordVO> listByStoreAndType(Long storeId, Byte wasteType);

}