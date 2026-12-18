package com.fci.employee.service.impl;

import cn.hutool.json.JSONUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.dto.CertificateSaveCmd;
import com.fci.employee.dto.CertificateVO;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.entity.Employee;
import com.fci.employee.entity.EmployeeCertificate;
import com.fci.employee.repository.EmployeeCertificateRepository;
import com.fci.employee.repository.EmployeeRepository;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.service.CertificateService;
import com.fci.employee.service.OperationLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 员工证照台账实现（hr-phase2-design.md §4.5、§6）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class CertificateServiceImpl implements CertificateService {

	private static final String MODULE_HR = "HR";

	private static final String TARGET_CERT = "CERTIFICATE";

	private static final String ACTION_CERT_SAVE = "CERT_SAVE";

	private static final String CERT_TYPE_HEALTH = "HEALTH";

	private static final Integer OPERATOR_TYPE_EMPLOYEE = 1;

	private static final int DEFAULT_EXPIRING_DAYS = 30;

	private final EmployeeCertificateRepository certificateRepository;

	private final EmployeeRepository employeeRepository;

	private final OperationLogService operationLogService;

	@Override
	public List<CertificateVO> listByEmployee(Long employeeId) {
		if (employeeId == null) {
			throw new BizException(ErrorCode.COMMON_400, "员工ID不能为空");
		}
		List<EmployeeCertificate> certificates = certificateRepository
			.findAllByEmployeeIdOrderByValidToDesc(employeeId);
		return certificates.stream().map(this::toVO).toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long create(CertificateSaveCmd cmd) {
		Long employeeId = cmd.getEmployeeId();
		if (employeeId == null || employeeRepository.findById(employeeId).isEmpty()) {
			throw new BizException(ErrorCode.COMMON_404, "员工不存在");
		}
		EmployeeCertificate certificate = new EmployeeCertificate();
		certificate.setEmployeeId(employeeId);
		certificate.setCertType(cmd.getCertType());
		certificate.setCertNo(cmd.getCertNo());
		certificate.setIssuer(cmd.getIssuer());
		certificate.setValidFrom(cmd.getValidFrom());
		certificate.setValidTo(cmd.getValidTo());
		certificate.setAttachment(cmd.getAttachment());
		certificateRepository.save(certificate);

		recordAudit(ACTION_CERT_SAVE, certificate.getId(), null, JSONUtil.toJsonStr(certificate));
		return certificate.getId();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void update(Long id, CertificateSaveCmd cmd) {
		EmployeeCertificate existing = id == null ? null : certificateRepository.findById(id).orElse(null);
		if (existing == null) {
			throw new BizException(ErrorCode.HR_007);
		}
		String beforeJson = JSONUtil.toJsonStr(existing);

		if (cmd.getCertType() != null) {
			existing.setCertType(cmd.getCertType());
		}
		if (cmd.getCertNo() != null) {
			existing.setCertNo(cmd.getCertNo());
		}
		if (cmd.getIssuer() != null) {
			existing.setIssuer(cmd.getIssuer());
		}
		if (cmd.getValidFrom() != null) {
			existing.setValidFrom(cmd.getValidFrom());
		}
		if (cmd.getValidTo() != null) {
			existing.setValidTo(cmd.getValidTo());
		}
		if (cmd.getAttachment() != null) {
			existing.setAttachment(cmd.getAttachment());
		}
		certificateRepository.save(existing);

		recordAudit(ACTION_CERT_SAVE, id, beforeJson,
				JSONUtil.toJsonStr(certificateRepository.findById(id).orElse(existing)));
	}

	@Override
	public List<CertificateVO> expiring(Integer days, Long storeId) {
		LocalDate today = LocalDate.now();
		LocalDate limit = today.plusDays(days == null || days < 0 ? DEFAULT_EXPIRING_DAYS : days);

		List<EmployeeCertificate> certificates;
		if (storeId != null) {
			List<Long> employeeIds = employeeRepository.findAllByStoreId(storeId)
				.stream()
				.map(Employee::getId)
				.toList();
			if (employeeIds.isEmpty()) {
				return List.of();
			}
			certificates = certificateRepository
				.findAllByValidToBetweenAndEmployeeIdInOrderByValidToAsc(today, limit, employeeIds);
		}
		else {
			certificates = certificateRepository.findAllByValidToBetweenOrderByValidToAsc(today, limit);
		}
		return certificates.stream().map(this::toVO).toList();
	}

	@Override
	public boolean hasValidHealthCert(Long empId, LocalDate date) {
		if (empId == null || date == null) {
			return false;
		}
		long validCount = certificateRepository
			.countByEmployeeIdAndCertTypeAndValidToGreaterThanEqual(empId, CERT_TYPE_HEALTH, date);
		if (validCount > 0) {
			return true;
		}
		Employee employee = employeeRepository.findById(empId).orElse(null);
		return employee != null && employee.getHealthCertExpire() != null
				&& !employee.getHealthCertExpire().isBefore(date);
	}

	private CertificateVO toVO(EmployeeCertificate certificate) {
		CertificateVO vo = new CertificateVO();
		vo.setId(certificate.getId());
		vo.setEmployeeId(certificate.getEmployeeId());
		vo.setCertType(certificate.getCertType());
		vo.setCertNo(certificate.getCertNo());
		vo.setIssuer(certificate.getIssuer());
		vo.setValidFrom(certificate.getValidFrom());
		vo.setValidTo(certificate.getValidTo());
		vo.setAttachment(certificate.getAttachment());
		vo.setRemainingDays(remainingDays(certificate.getValidTo()));
		vo.setCreateTime(certificate.getCreateTime());
		vo.setUpdateTime(certificate.getUpdateTime());
		return vo;
	}

	private Long remainingDays(LocalDate validTo) {
		return validTo == null ? null : ChronoUnit.DAYS.between(LocalDate.now(), validTo);
	}

	private void recordAudit(String action, Long targetId, String beforeJson, String afterJson) {
		OperationLogCmd cmd = new OperationLogCmd();
		cmd.setOperatorEmpId(OperatorContext.currentEmpId());
		cmd.setOperatorType(OPERATOR_TYPE_EMPLOYEE);
		cmd.setModule(MODULE_HR);
		cmd.setAction(action);
		cmd.setTargetType(TARGET_CERT);
		cmd.setTargetId(targetId);
		cmd.setBeforeJson(beforeJson);
		cmd.setAfterJson(afterJson);
		operationLogService.record(cmd);
	}

}