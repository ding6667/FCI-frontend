package com.fci.stk.service;

import com.fci.stk.dto.TransferOrderSaveCmd;
import com.fci.stk.dto.TransferOrderVO;

import java.util.List;

/**
 * 库存调拨单服务（单头+明细），契约见 docs/sql/04_STK_储鲜与损耗管控.sql（BR-07/BR-10）。
 *
 * @author fci
 */
public interface TransferOrderService {

	/**
	 * 创建调拨单（单头+按批次明细），汇总申请总量。
	 * @param cmd 调拨单信息
	 * @return 新调拨单ID
	 */
	Long create(TransferOrderSaveCmd cmd);

	/**
	 * 按ID查询调拨单详情，含明细。
	 * @param id 调拨单ID
	 * @return 调拨单视图
	 */
	TransferOrderVO getById(Long id);

	/**
	 * 按调出门店查询调拨单列表。
	 * @param fromStoreId 调出门店ID
	 * @return 调拨单列表
	 */
	List<TransferOrderVO> listByFromStore(Long fromStoreId);

	/**
	 * 按状态查询调拨单列表。
	 * @param status 状态：0-草稿 1-审批中 2-待出库 3-在途 4-已入库 5-差异处理中 6-已关闭 7-已驳回
	 * @return 调拨单列表
	 */
	List<TransferOrderVO> listByStatus(Byte status);

}