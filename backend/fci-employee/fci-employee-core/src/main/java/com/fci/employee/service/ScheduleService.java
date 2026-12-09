package com.fci.employee.service;

import com.fci.employee.dto.BatchResult;
import com.fci.employee.dto.ScheduleBatchCmd;
import com.fci.employee.dto.ScheduleCopyCmd;
import com.fci.employee.dto.ScheduleVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 周排班服务（hr-phase2-design.md §4.2、§6）。
 *
 * @author fci
 */
public interface ScheduleService {

	/**
	 * 排班区间查询（区间不超过31天）。
	 * @param storeId 门店ID，可空
	 * @param startDate 起始日
	 * @param endDate 结束日
	 * @return 排班视图列表
	 */
	List<ScheduleVO> list(Long storeId, LocalDate startDate, LocalDate endDate);

	/**
	 * 批量排班：逐条校验，单条失败不阻断整批。
	 * @param cmd 批量入参
	 * @param operatorEmpId 操作人员工ID
	 * @return 成功条数与失败明细
	 */
	BatchResult batchSave(ScheduleBatchCmd cmd, Long operatorEmpId);

	/**
	 * 周复制：按源周排班生成目标周，逐条走批量校验。
	 * @param cmd 复制入参
	 * @param operatorEmpId 操作人员工ID
	 * @return 成功条数与失败明细
	 */
	BatchResult copyWeek(ScheduleCopyCmd cmd, Long operatorEmpId);

	/**
	 * 发布排班：草稿→发布，发布前校验排班规则。
	 * @param id 排班ID
	 * @param operatorEmpId 操作人员工ID
	 */
	void publish(Long id, Long operatorEmpId);

	/**
	 * 锁定排班：发布→锁定。
	 * @param id 排班ID
	 * @param operatorEmpId 操作人员工ID
	 */
	void lock(Long id, Long operatorEmpId);

	/**
	 * 我的排班（SELF）。
	 * @param startDate 起始日
	 * @param endDate 结束日
	 * @return 本人排班视图列表
	 */
	List<ScheduleVO> mine(LocalDate startDate, LocalDate endDate);

}