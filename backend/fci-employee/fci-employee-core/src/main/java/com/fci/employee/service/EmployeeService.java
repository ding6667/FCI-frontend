package com.fci.employee.service;

import com.fci.employee.dto.EmployeeQuery;
import com.fci.employee.dto.EmployeeSaveCmd;
import com.fci.employee.dto.EmployeeVO;
import com.fci.employee.dto.LoginResult;
import com.fci.employee.dto.PageData;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 员工服务，对应设计契约 C-SVC-EMP@1。方法签名由 T2 冻结，实现方不得修改。
 *
 * @author employee-system
 */
public interface EmployeeService {

	/**
	 * 登录校验：执行 C-AUTH@1 的锁定、状态、口令校验与登录时间回写；失败抛 SYS_001 / SYS_003
	 * @param loginName 工号 / 登录名 / 手机号任一
	 * @param pwd 明文口令
	 * @return 登录结果
	 */
	LoginResult login(String loginName, String pwd);

	/**
	 * 权限判定，语义见 C-PERM@1
	 * @param empId 员工ID
	 * @param permCode 权限码
	 * @return 是否有权限
	 */
	boolean hasPermission(Long empId, String permCode);

	/**
	 * 离职停用
	 * @param empId 员工ID
	 * @param leaveDate 离职日期
	 */
	void disableOnLeave(Long empId, LocalDate leaveDate);

	/**
	 * 设置自批额度
	 * @param empId 员工ID
	 * @param limit 新额度
	 * @param operatorEmpId 操作人员工ID
	 */
	void setApprovalLimit(Long empId, BigDecimal limit, Long operatorEmpId);

	/**
	 * 员工分页，应用 C-PERM@1 数据范围
	 * @param query 查询条件
	 * @return 分页结果
	 */
	PageData<EmployeeVO> pageEmployees(EmployeeQuery query);

	/**
	 * 员工详情
	 * @param empId 员工ID
	 * @return 员工视图
	 */
	EmployeeVO getEmployee(Long empId);

	/**
	 * 登录态信息
	 * @param empId 员工ID
	 * @return 登录结果
	 */
	LoginResult getLoginResult(Long empId);

	/**
	 * 入职
	 * @param cmd 入职信息
	 * @param operatorEmpId 操作人员工ID
	 * @return 新员工ID
	 */
	Long createEmployee(EmployeeSaveCmd cmd, Long operatorEmpId);

	/**
	 * 更新员工资料（不允许改工号、登录名、口令）
	 * @param empId 员工ID
	 * @param cmd 资料
	 * @param operatorEmpId 操作人员工ID
	 */
	void updateEmployee(Long empId, EmployeeSaveCmd cmd, Long operatorEmpId);

	/**
	 * 重置口令
	 * @param empId 员工ID
	 * @param newPassword 新明文口令
	 * @param operatorEmpId 操作人员工ID
	 */
	void resetPassword(Long empId, String newPassword, Long operatorEmpId);

	/**
	 * 冻结 / 解冻
	 * @param empId 员工ID
	 * @param status 目标状态，仅允许 1 与 2
	 * @param operatorEmpId 操作人员工ID
	 */
	void changeStatus(Long empId, Integer status, Long operatorEmpId);

	/**
	 * 全量替换员工角色
	 * @param empId 员工ID
	 * @param roleIds 角色ID集合
	 * @param operatorEmpId 操作人员工ID
	 */
	void assignRoles(Long empId, List<Long> roleIds, Long operatorEmpId);

	/**
	 * 额度内判定，只读
	 * @param empId 员工ID
	 * @param amount 金额
	 * @return 是否在自批额度内且员工在职
	 */
	boolean withinLimit(Long empId, BigDecimal amount);

}