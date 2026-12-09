package com.fci.employee.service.impl;

import cn.hutool.core.util.DesensitizedUtil;
import cn.hutool.json.JSONUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.dto.EmployeeProfileSaveCmd;
import com.fci.employee.dto.EmployeeProfileVO;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.entity.Employee;
import com.fci.employee.repository.EmployeeRepository;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.service.CertificateService;
import com.fci.employee.service.EmployeeProfileService;
import com.fci.employee.service.OperationLogService;
import com.fci.store.api.dto.StoreBrief;
import com.fci.store.api.dto.StoreBriefResponse;
import com.fci.store.api.service.RemoteStoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 员工档案扩展字段实现（hr-phase2-design.md §2.1、§4.6）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class EmployeeProfileServiceImpl implements EmployeeProfileService {

	private static final String MODULE_HR = "HR";

	private static final String TARGET_EMPLOYEE = "EMPLOYEE";

	private static final String ACTION_PROFILE_UPDATE = "PROFILE_UPDATE";

	private static final Integer OPERATOR_TYPE_EMPLOYEE = 1;

	private final EmployeeRepository employeeRepository;

	private final RemoteStoreService remoteStoreService;

	private final CertificateService certificateService;

	private final OperationLogService operationLogService;

	@Override
	public EmployeeProfileVO getProfile(Long empId) {
		Employee employee = requireEmployee(empId);
		EmployeeProfileVO vo = new EmployeeProfileVO();
		vo.setId(employee.getId());
		vo.setEmpNo(employee.getEmpNo());
		vo.setEmpName(employee.getEmpName());
		vo.setStoreId(employee.getStoreId());
		vo.setStoreName(loadStoreName(employee.getStoreId()));
		vo.setJobTitle(employee.getJobTitle());
		vo.setStatus(employee.getStatus());
		vo.setEntryDate(employee.getEntryDate());
		vo.setIdCard(maskIdCard(employee.getIdCard()));
		vo.setGender(employee.getGender());
		vo.setBirthDate(employee.getBirthDate());
		vo.setEmergencyContact(employee.getEmergencyContact());
		vo.setEmergencyPhone(employee.getEmergencyPhone());
		vo.setAddress(employee.getAddress());
		vo.setEmploymentType(employee.getEmploymentType());
		vo.setProbationEnd(employee.getProbationEnd());
		vo.setContractStart(employee.getContractStart());
		vo.setContractEnd(employee.getContractEnd());
		vo.setLeaveDate(employee.getLeaveDate());
		vo.setLeaveReason(employee.getLeaveReason());
		vo.setSupervisorId(employee.getSupervisorId());
		vo.setSupervisorName(loadSupervisorName(employee.getSupervisorId()));
		vo.setRehireFlag(employee.getRehireFlag());
		vo.setCertificates(certificateService.listByEmployee(empId));
		return vo;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateProfile(Long empId, EmployeeProfileSaveCmd cmd) {
		Employee employee = requireEmployee(empId);
		String beforeJson = JSONUtil.toJsonStr(employee);

		if (cmd.getIdCard() != null) {
			employee.setIdCard(cmd.getIdCard());
		}
		if (cmd.getGender() != null) {
			employee.setGender(cmd.getGender());
		}
		if (cmd.getBirthDate() != null) {
			employee.setBirthDate(cmd.getBirthDate());
		}
		if (cmd.getEmergencyContact() != null) {
			employee.setEmergencyContact(cmd.getEmergencyContact());
		}
		if (cmd.getEmergencyPhone() != null) {
			employee.setEmergencyPhone(cmd.getEmergencyPhone());
		}
		if (cmd.getAddress() != null) {
			employee.setAddress(cmd.getAddress());
		}
		if (cmd.getEmploymentType() != null) {
			employee.setEmploymentType(cmd.getEmploymentType());
		}
		if (cmd.getProbationEnd() != null) {
			employee.setProbationEnd(cmd.getProbationEnd());
		}
		if (cmd.getContractStart() != null) {
			employee.setContractStart(cmd.getContractStart());
		}
		if (cmd.getContractEnd() != null) {
			employee.setContractEnd(cmd.getContractEnd());
		}
		if (cmd.getLeaveDate() != null) {
			employee.setLeaveDate(cmd.getLeaveDate());
		}
		if (cmd.getLeaveReason() != null) {
			employee.setLeaveReason(cmd.getLeaveReason());
		}
		if (cmd.getSupervisorId() != null) {
			employee.setSupervisorId(cmd.getSupervisorId());
		}
		if (cmd.getRehireFlag() != null) {
			employee.setRehireFlag(cmd.getRehireFlag());
		}

		recordAudit(ACTION_PROFILE_UPDATE, empId, beforeJson,
				JSONUtil.toJsonStr(employeeRepository.findById(empId).orElse(employee)));
	}

	private Employee requireEmployee(Long empId) {
		Employee employee = empId == null ? null : employeeRepository.findById(empId).orElse(null);
		if (employee == null) {
			throw new BizException(ErrorCode.COMMON_404, "员工不存在");
		}
		return employee;
	}

	/**
	 * 门店名经 fci-store 只读接口获取；该服务不可用时降级为 null，不阻断档案查询。
	 */
	private String loadStoreName(Long storeId) {
		if (storeId == null) {
			return null;
		}
		try {
			StoreBriefResponse response = remoteStoreService.brief(storeId);
			StoreBrief brief = response == null ? null : response.data();
			return brief == null ? null : brief.storeName();
		}
		catch (Exception e) {
			return null;
		}
	}

	private String loadSupervisorName(Long supervisorId) {
		if (supervisorId == null) {
			return null;
		}
		Employee supervisor = employeeRepository.findById(supervisorId).orElse(null);
		return supervisor == null ? null : supervisor.getEmpName();
	}

	private String maskIdCard(String idCard) {
		if (idCard == null || idCard.length() < 8) {
			return idCard;
		}
		return DesensitizedUtil.idCardNum(idCard, 3, 4);
	}

	private void recordAudit(String action, Long targetId, String beforeJson, String afterJson) {
		OperationLogCmd audit = new OperationLogCmd();
		audit.setOperatorEmpId(OperatorContext.currentEmpId());
		audit.setOperatorType(OPERATOR_TYPE_EMPLOYEE);
		audit.setModule(MODULE_HR);
		audit.setAction(action);
		audit.setTargetType(TARGET_EMPLOYEE);
		audit.setTargetId(targetId);
		audit.setBeforeJson(beforeJson);
		audit.setAfterJson(afterJson);
		operationLogService.record(audit);
	}

}