package com.fci.employee.service;

import com.fci.common.api.PageResult;
import com.fci.employee.dto.LeaveBalanceVO;
import com.fci.employee.dto.LeaveSubmitCmd;
import com.fci.employee.dto.LeaveVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 请假服务，契约见 hr-phase2-design.md §4.4、§6。
 *
 * @author fci
 */
public interface LeaveService {

	/**
	 * 提交请假：校验余额（HR_004）与已发布排班冲突（HR_005）后落单并提交审批
	 * @param cmd 请假入参
	 * @return 请假单视图（含审批单号）
	 */
	LeaveVO submit(LeaveSubmitCmd cmd);

	/**
	 * 撤销请假单，仅待审状态可撤销
	 * @param id 请假单ID
	 */
	void cancel(Long id);

	/**
	 * 请假单分页查询，受当前登录人数据范围约束
	 * @param employeeId 员工ID，可空
	 * @param storeId 门店ID，可空
	 * @param status 状态，可空
	 * @param startDate 起始日期，可空
	 * @param endDate 结束日期，可空
	 * @param current 页码，从 1 开始
	 * @param size 每页条数
	 * @return 分页结果
	 */
	PageResult<LeaveVO> pageLeaves(Long employeeId, Long storeId, Integer status, LocalDate startDate,
			LocalDate endDate, long current, long size);

	/**
	 * 假期余额查询，本人或持有 hr:leave 权限者可见
	 * @param employeeId 员工ID，可空表示本人
	 * @param year 年度，可空表示当年
	 * @return 余额列表
	 */
	List<LeaveBalanceVO> balance(Long employeeId, Integer year);

	/**
	 * 审批回写：扫描待审请假单，通过置 1 并扣减余额，驳回置 2；条件 UPDATE status=0 保证幂等
	 * @return 本次流转的单据数
	 */
	int syncApproval();

}