package com.fci.employee.service;

import com.fci.employee.dto.CertificateSaveCmd;
import com.fci.employee.dto.CertificateVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 员工证照服务，契约见 hr-phase2-design.md §4.5、§6。
 *
 * @author fci
 */
public interface CertificateService {

	/**
	 * 按员工查询证照台账。
	 * @param employeeId 员工ID
	 * @return 证照列表
	 */
	List<CertificateVO> listByEmployee(Long employeeId);

	/**
	 * 新增证照。
	 * @param cmd 证照信息
	 * @return 新证照ID
	 */
	Long create(CertificateSaveCmd cmd);

	/**
	 * 更新证照。
	 * @param id 证照ID
	 * @param cmd 证照信息
	 */
	void update(Long id, CertificateSaveCmd cmd);

	/**
	 * 到期预警：返回今日起 days 天内到期的证照，含剩余天数。
	 * @param days 预警天数，为空按 30 天
	 * @param storeId 门店ID，可空表示不限门店
	 * @return 临期证照列表
	 */
	List<CertificateVO> expiring(Integer days, Long storeId);

	/**
	 * 判定员工在指定日期是否持有有效健康证：先查证照台账（HEALTH 且 validTo>=date），
	 * 无有效记录时回退员工表 healthCertExpire。
	 * @param empId 员工ID
	 * @param date 判定日期
	 * @return 是否有有效健康证
	 */
	boolean hasValidHealthCert(Long empId, LocalDate date);

}