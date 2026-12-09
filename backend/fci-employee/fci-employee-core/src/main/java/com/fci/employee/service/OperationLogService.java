package com.fci.employee.service;

import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.dto.OperationLogQuery;
import com.fci.employee.dto.OperationLogVO;
import com.fci.employee.dto.PageData;

/**
 * 操作审计服务，契约见 C-LOG@1。
 *
 * @author employee-system
 */
public interface OperationLogService {

	/**
	 * 写入一条审计流水；内部吞掉全部异常，不向调用方抛出、不影响主业务。
	 * @param cmd 审计指令
	 */
	void record(OperationLogCmd cmd);

	/**
	 * 按模块/动作/目标/时间范围分页查询审计流水。
	 * @param query 查询条件
	 * @return 分页结果
	 */
	PageData<OperationLogVO> pageLogs(OperationLogQuery query);

}