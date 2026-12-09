package com.fci.employee.service;

import com.fci.employee.dto.ShiftSaveCmd;
import com.fci.employee.dto.ShiftVO;

import java.util.List;

/**
 * 班次定义服务（hr-phase2-design.md §4.1、§6）。
 *
 * @author fci
 */
public interface ShiftService {

	/**
	 * 班次列表，按数据范围（ALL/STORE/SELF）收敛门店范围。
	 * @param storeId 门店ID，可空
	 * @return 班次视图列表
	 */
	List<ShiftVO> list(Long storeId);

	/**
	 * 新建班次。
	 * @param cmd 班次入参
	 * @param operatorEmpId 操作人员工ID
	 * @return 新班次ID
	 */
	Long create(ShiftSaveCmd cmd, Long operatorEmpId);

	/**
	 * 更新班次。
	 * @param id 班次ID
	 * @param cmd 班次入参
	 * @param operatorEmpId 操作人员工ID
	 */
	void update(Long id, ShiftSaveCmd cmd, Long operatorEmpId);

	/**
	 * 删除班次；被未删除排班引用时拒绝（HR_009）。
	 * @param id 班次ID
	 * @param operatorEmpId 操作人员工ID
	 */
	void delete(Long id, Long operatorEmpId);

}