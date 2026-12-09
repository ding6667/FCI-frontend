package com.fci.employee.service;

import com.fci.employee.dto.EmployeeProfileSaveCmd;
import com.fci.employee.dto.EmployeeProfileVO;

/**
 * 员工档案扩展服务，契约见 hr-phase2-design.md §4.6。
 *
 * @author fci
 */
public interface EmployeeProfileService {

	/**
	 * 查询员工档案扩展视图（含证照列表与直属上级姓名，身份证脱敏）。
	 * @param empId 员工ID
	 * @return 档案视图
	 */
	EmployeeProfileVO getProfile(Long empId);

	/**
	 * 更新员工档案扩展字段（不允许改工号、登录名、口令）。
	 * @param empId 员工ID
	 * @param cmd 扩展字段
	 */
	void updateProfile(Long empId, EmployeeProfileSaveCmd cmd);

}