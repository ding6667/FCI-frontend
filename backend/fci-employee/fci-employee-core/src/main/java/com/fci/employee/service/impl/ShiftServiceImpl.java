package com.fci.employee.service.impl;

import cn.hutool.json.JSONUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.dto.ShiftSaveCmd;
import com.fci.employee.dto.ShiftVO;
import com.fci.employee.entity.Shift;
import com.fci.employee.repository.ShiftRepository;
import com.fci.employee.repository.WorkScheduleRepository;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.service.DataScopeHelper;
import com.fci.employee.service.OperationLogService;
import com.fci.employee.service.ShiftService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 班次定义实现（hr-phase2-design.md §4.1、§6）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class ShiftServiceImpl implements ShiftService {

	private static final String MODULE_HR = "HR";

	private static final String TARGET_SHIFT = "SHIFT";

	private static final int OPERATOR_TYPE_EMPLOYEE = 1;

	private static final int SHIFT_ENABLED = 1;

	private final ShiftRepository shiftRepository;

	private final WorkScheduleRepository workScheduleRepository;

	private final DataScopeHelper dataScopeHelper;

	private final OperationLogService operationLogService;

	@Override
	public List<ShiftVO> list(Long storeId) {
		Long effectiveStore = effectiveStore(storeId);
		List<Shift> shifts = effectiveStore != null
				? shiftRepository.findAllByStoreIdOrderByStoreIdAscShiftCodeAsc(effectiveStore)
				: shiftRepository.findAllByOrderByStoreIdAscShiftCodeAsc();
		return shifts.stream().map(this::toVO).toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long create(ShiftSaveCmd cmd, Long operatorEmpId) {
		assertStoreWritable(cmd.getStoreId());
		assertCodeUnique(cmd.getStoreId(), cmd.getShiftCode(), null);
		Shift shift = new Shift();
		shift.setStoreId(cmd.getStoreId());
		shift.setShiftCode(cmd.getShiftCode());
		shift.setShiftName(cmd.getShiftName());
		shift.setStartTime(cmd.getStartTime());
		shift.setEndTime(cmd.getEndTime());
		shift.setBreakMinutes(cmd.getBreakMinutes() == null ? 0 : cmd.getBreakMinutes());
		shift.setCrossDay(cmd.getCrossDay() == null ? 0 : cmd.getCrossDay());
		shift.setStatus(SHIFT_ENABLED);
		shift.setRemark(cmd.getRemark());
		try {
			shiftRepository.save(shift);
		}
		catch (DataIntegrityViolationException ex) {
			throw new BizException(ErrorCode.COMMON_409, "班次编码已存在");
		}
		recordAudit(operatorEmpId, "SHIFT_SAVE", shift.getId(), null, JSONUtil.toJsonStr(shift));
		return shift.getId();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void update(Long id, ShiftSaveCmd cmd, Long operatorEmpId) {
		Shift existing = requireShift(id);
		assertStoreWritable(existing.getStoreId());
		assertCodeUnique(existing.getStoreId(), cmd.getShiftCode(), id);
		String beforeJson = JSONUtil.toJsonStr(existing);

		existing.setShiftCode(cmd.getShiftCode());
		existing.setShiftName(cmd.getShiftName());
		existing.setStartTime(cmd.getStartTime());
		existing.setEndTime(cmd.getEndTime());
		existing.setBreakMinutes(cmd.getBreakMinutes() == null ? 0 : cmd.getBreakMinutes());
		existing.setCrossDay(cmd.getCrossDay() == null ? 0 : cmd.getCrossDay());
		existing.setRemark(cmd.getRemark());
		try {
			shiftRepository.save(existing);
		}
		catch (DataIntegrityViolationException ex) {
			throw new BizException(ErrorCode.COMMON_409, "班次编码已存在");
		}
		recordAudit(operatorEmpId, "SHIFT_SAVE", id, beforeJson, JSONUtil.toJsonStr(existing));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void delete(Long id, Long operatorEmpId) {
		Shift existing = requireShift(id);
		assertStoreWritable(existing.getStoreId());
		long referenced = workScheduleRepository.countByShiftId(id);
		if (referenced > 0) {
			throw new BizException(ErrorCode.HR_009);
		}
		shiftRepository.softDeleteById(id);
		recordAudit(operatorEmpId, "SHIFT_SAVE", id, JSONUtil.toJsonStr(existing), null);
	}

	private Shift requireShift(Long id) {
		Shift shift = id == null ? null : shiftRepository.findById(id).orElse(null);
		if (shift == null) {
			throw new BizException(ErrorCode.COMMON_404, "班次不存在");
		}
		return shift;
	}

	private void assertCodeUnique(Long storeId, String shiftCode, Long excludeId) {
		boolean exists = excludeId == null
				? shiftRepository.existsByStoreIdAndShiftCode(storeId, shiftCode)
				: shiftRepository.existsByStoreIdAndShiftCodeAndIdNot(storeId, shiftCode, excludeId);
		if (exists) {
			throw new BizException(ErrorCode.COMMON_409, "班次编码已存在");
		}
	}

	/**
	 * 列表可见门店：无登录上下文时按入参；否则非 ALL 范围强制收敛到本店。
	 */
	private Long effectiveStore(Long storeId) {
		Long empId = OperatorContext.currentEmpId();
		if (empId == null) {
			return storeId;
		}
		DataScopeHelper.DataScope scope = dataScopeHelper.resolve(empId);
		if (scope.isAll()) {
			return storeId;
		}
		return scope.storeId();
	}

	/**
	 * 写操作门店校验：非 ALL 范围只允许操作本店。
	 */
	private void assertStoreWritable(Long storeId) {
		Long empId = OperatorContext.currentEmpId();
		if (empId == null) {
			return;
		}
		DataScopeHelper.DataScope scope = dataScopeHelper.resolve(empId);
		if (!scope.isAll() && !Objects.equals(storeId, scope.storeId())) {
			throw new BizException(ErrorCode.COMMON_403, "无权操作该门店班次");
		}
	}

	private ShiftVO toVO(Shift source) {
		ShiftVO vo = new ShiftVO();
		vo.setId(source.getId());
		vo.setStoreId(source.getStoreId());
		vo.setShiftCode(source.getShiftCode());
		vo.setShiftName(source.getShiftName());
		vo.setStartTime(source.getStartTime());
		vo.setEndTime(source.getEndTime());
		vo.setBreakMinutes(source.getBreakMinutes());
		vo.setCrossDay(source.getCrossDay());
		vo.setStatus(source.getStatus());
		vo.setRemark(source.getRemark());
		vo.setCreateTime(source.getCreateTime());
		vo.setUpdateTime(source.getUpdateTime());
		return vo;
	}

	private void recordAudit(Long operatorEmpId, String action, Long targetId, String beforeJson, String afterJson) {
		OperationLogCmd cmd = new OperationLogCmd();
		cmd.setOperatorEmpId(operatorEmpId);
		cmd.setOperatorType(OPERATOR_TYPE_EMPLOYEE);
		cmd.setModule(MODULE_HR);
		cmd.setAction(action);
		cmd.setTargetType(TARGET_SHIFT);
		cmd.setTargetId(targetId);
		cmd.setBeforeJson(beforeJson);
		cmd.setAfterJson(afterJson);
		operationLogService.record(cmd);
	}

}