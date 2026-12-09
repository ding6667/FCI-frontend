package com.fci.employee.service;

import com.fci.common.api.PageResult;
import com.fci.employee.dto.AttendanceFixCmd;
import com.fci.employee.dto.AttendanceImportItem;
import com.fci.employee.dto.AttendanceImportResult;
import com.fci.employee.dto.AttendancePatchCmd;
import com.fci.employee.dto.AttendanceSummaryVO;
import com.fci.employee.dto.AttendanceVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 考勤服务，契约见 hr-phase2-design.md §4.3、§6。
 *
 * @author fci
 */
public interface AttendanceService {

	/**
	 * 导入打卡明细：按 employeeNo 匹配员工，逐条去重入库，并重算受影响的考勤日。
	 * @param items 打卡明细，单次不超过 5000 条
	 * @return 导入结果
	 */
	AttendanceImportResult importPunches(List<AttendanceImportItem> items);

	/**
	 * 考勤分页查询，受当前登录人数据范围约束
	 * @param storeId 门店ID，可空
	 * @param employeeId 员工ID，可空
	 * @param startDate 起始日期，可空
	 * @param endDate 结束日期，可空
	 * @param absentFlag 是否旷工，可空
	 * @param current 页码，从 1 开始
	 * @param size 每页条数
	 * @return 分页结果
	 */
	PageResult<AttendanceVO> pageAttendance(Long storeId, Long employeeId, LocalDate startDate, LocalDate endDate,
			Integer absentFlag, long current, long size);

	/**
	 * 考勤区间汇总，受当前登录人数据范围约束
	 * @param storeId 门店ID，可空
	 * @param employeeId 员工ID，可空
	 * @param startDate 起始日期，可空
	 * @param endDate 结束日期，可空
	 * @return 汇总视图
	 */
	AttendanceSummaryVO summary(Long storeId, Long employeeId, LocalDate startDate, LocalDate endDate);

	/**
	 * 考勤修正；locked_flag=1 时拒绝（HR_006）
	 * @param id 考勤ID
	 * @param cmd 修正入参
	 */
	void fix(Long id, AttendanceFixCmd cmd);

	/**
	 * 补卡：生成 source=2 打卡明细，按补卡重算当日并记审计
	 * @param cmd 补卡入参
	 * @return 打卡明细ID
	 */
	Long patch(AttendancePatchCmd cmd);

	/**
	 * 我的考勤（登录态 + 本人数据范围）
	 * @param startDate 起始日期，可空
	 * @param endDate 结束日期，可空
	 * @return 考勤列表
	 */
	List<AttendanceVO> mine(LocalDate startDate, LocalDate endDate);

	/**
	 * 重算单日考勤；已锁定（locked_flag=1）的汇总不被覆盖。
	 * @param employeeId 员工ID
	 * @param workDate 考勤日期
	 * @param source 汇总来源：1-导入 2-手工 3-补卡
	 */
	void recalcDay(Long employeeId, LocalDate workDate, int source);

}