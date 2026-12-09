package com.fci.employee.service.impl;

import cn.hutool.json.JSONUtil;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.dto.AttendanceFixCmd;
import com.fci.employee.dto.AttendanceImportItem;
import com.fci.employee.dto.AttendanceImportResult;
import com.fci.employee.dto.AttendancePatchCmd;
import com.fci.employee.dto.AttendanceSummaryVO;
import com.fci.employee.dto.AttendanceVO;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.entity.Attendance;
import com.fci.employee.entity.AttendanceRecord;
import com.fci.employee.entity.Employee;
import com.fci.employee.entity.LeaveRequest;
import com.fci.employee.entity.Shift;
import com.fci.employee.entity.WorkSchedule;
import com.fci.employee.repository.AttendanceRecordRepository;
import com.fci.employee.repository.AttendanceRepository;
import com.fci.employee.repository.EmployeeRepository;
import com.fci.employee.repository.LeaveRequestRepository;
import com.fci.employee.repository.ShiftRepository;
import com.fci.employee.repository.WorkScheduleRepository;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.service.AttendanceService;
import com.fci.employee.service.DataScopeHelper;
import com.fci.employee.service.DataScopeHelper.DataScope;
import com.fci.employee.service.OperationLogService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 考勤服务实现，算法口径见 hr-phase2-design.md §4.3。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

	private static final int MAX_IMPORT_SIZE = 5000;

	private static final int SOURCE_IMPORT = 1;

	private static final int SOURCE_MANUAL = 2;

	private static final int SOURCE_PATCH = 3;

	private static final int RECORD_SOURCE_DEVICE = 1;

	private static final int RECORD_SOURCE_PATCH = 2;

	private static final int LOCKED = 1;

	private static final int UNLOCKED = 0;

	private static final int LEAVE_APPROVED = 1;

	private static final String MODULE_HR = "HR";

	private static final String TARGET_ATTENDANCE = "ATTENDANCE";

	private static final String TARGET_ATTENDANCE_RECORD = "ATTENDANCE_RECORD";

	private static final String ACTION_IMPORT = "ATTENDANCE_IMPORT";

	private static final String ACTION_FIX = "ATTENDANCE_FIX";

	private static final String ACTION_PATCH = "ATTENDANCE_PATCH";

	private static final int OPERATOR_TYPE_EMPLOYEE = 1;

	private final AttendanceRepository attendanceRepository;

	private final AttendanceRecordRepository attendanceRecordRepository;

	private final LeaveRequestRepository leaveRequestRepository;

	private final WorkScheduleRepository workScheduleRepository;

	private final ShiftRepository shiftRepository;

	private final EmployeeRepository employeeRepository;

	private final DataScopeHelper dataScopeHelper;

	private final OperationLogService operationLogService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public AttendanceImportResult importPunches(List<AttendanceImportItem> items) {
		if (items == null || items.isEmpty()) {
			throw new BizException(ErrorCode.COMMON_400, "导入列表不能为空");
		}
		if (items.size() > MAX_IMPORT_SIZE) {
			throw new BizException(ErrorCode.COMMON_400, "单次导入不能超过" + MAX_IMPORT_SIZE + "条");
		}

		AttendanceImportResult result = new AttendanceImportResult();
		Set<String> batchKeys = new LinkedHashSet<>();
		Set<DayKey> affectedDays = new LinkedHashSet<>();

		for (AttendanceImportItem item : items) {
			if (item == null || !StringUtils.hasText(item.getEmployeeNo()) || item.getPunchTime() == null) {
				result.getFailures().add(failure(item, ErrorCode.COMMON_400, "员工编号或打卡时间缺失"));
				continue;
			}
			Employee employee = findByEmpNo(item.getEmployeeNo().trim());
			if (employee == null) {
				result.getFailures().add(failure(item, ErrorCode.COMMON_400, "员工编号不存在"));
				continue;
			}
			String dedupKey = employee.getId() + "|" + item.getPunchTime();
			if (!batchKeys.add(dedupKey)) {
				result.setSkipped(result.getSkipped() + 1);
				continue;
			}
			if (attendanceRecordRepository.existsByEmployeeIdAndPunchTime(employee.getId(), item.getPunchTime())) {
				result.setSkipped(result.getSkipped() + 1);
				continue;
			}

			AttendanceRecord record = new AttendanceRecord();
			record.setEmployeeId(employee.getId());
			record.setPunchTime(item.getPunchTime());
			record.setDeviceId(item.getDeviceId());
			record.setSource(RECORD_SOURCE_DEVICE);
			attendanceRecordRepository.save(record);
			result.setAccepted(result.getAccepted() + 1);
			affectedDays.add(new DayKey(employee.getId(), item.getPunchTime().toLocalDate()));
		}

		for (DayKey day : affectedDays) {
			recalcDay(day.employeeId(), day.workDate(), SOURCE_IMPORT);
		}

		Map<String, Object> after = new LinkedHashMap<>();
		after.put("accepted", result.getAccepted());
		after.put("skipped", result.getSkipped());
		after.put("failureCount", result.getFailures().size());
		recordAudit(ACTION_IMPORT, TARGET_ATTENDANCE, null, null, JSONUtil.toJsonStr(after));
		return result;
	}

	@Override
	public PageResult<AttendanceVO> pageAttendance(Long storeId, Long employeeId, LocalDate startDate,
			LocalDate endDate, Integer absentFlag, long current, long size) {
		Specification<Attendance> spec = buildSpec(storeId, employeeId, startDate, endDate, absentFlag);
		int pageIndex = (int) Math.max(current - 1, 0);
		int pageSize = (int) (size <= 0 ? 10 : size);
		Pageable pageable = PageRequest.of(pageIndex, pageSize,
				Sort.by(Sort.Order.desc("workDate"), Sort.Order.desc("id")));
		Page<Attendance> page = attendanceRepository.findAll(spec, pageable);
		return PageResult.of(toVOList(page.getContent()), page.getTotalElements(), current, size);
	}

	@Override
	public AttendanceSummaryVO summary(Long storeId, Long employeeId, LocalDate startDate, LocalDate endDate) {
		Specification<Attendance> spec = buildSpec(storeId, employeeId, startDate, endDate, null);
		List<Attendance> records = attendanceRepository.findAll(spec,
				Sort.by(Sort.Order.desc("workDate"), Sort.Order.desc("id")));
		long totalShould = 0;
		long totalActual = 0;
		long totalOvertime = 0;
		int lateCount = 0;
		int absentCount = 0;
		for (Attendance record : records) {
			totalShould += nullToZero(record.getShouldMinutes());
			totalActual += nullToZero(record.getActualMinutes());
			totalOvertime += nullToZero(record.getOvertimeMinutes());
			if (nullToZero(record.getLateMinutes()) > 0) {
				lateCount++;
			}
			if (nullToZero(record.getAbsentFlag()) == 1) {
				absentCount++;
			}
		}

		AttendanceSummaryVO summary = new AttendanceSummaryVO();
		summary.setTotalMinutes(totalActual);
		summary.setOvertimeMinutes(totalOvertime);
		summary.setLateCount(lateCount);
		summary.setAbsentCount(absentCount);
		summary.setAttendanceRate(totalShould <= 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
				: BigDecimal.valueOf(totalActual * 100.0 / totalShould).setScale(2, RoundingMode.HALF_UP));
		return summary;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void fix(Long id, AttendanceFixCmd cmd) {
		Attendance existing = id == null ? null : attendanceRepository.findById(id).orElse(null);
		if (existing == null) {
			throw new BizException(ErrorCode.COMMON_404, "考勤记录不存在");
		}
		if (Integer.valueOf(LOCKED).equals(existing.getLockedFlag())) {
			throw new BizException(ErrorCode.HR_006);
		}

		int rows = attendanceRepository.fixIfUnlocked(id, cmd.getShouldMinutes(), cmd.getActualMinutes(),
				cmd.getLateMinutes(), cmd.getEarlyMinutes(), cmd.getAbsentFlag(), cmd.getOvertimeMinutes(),
				SOURCE_MANUAL, UNLOCKED);
		if (rows == 0) {
			// 条件 UPDATE 未命中说明期间已被锁定
			throw new BizException(ErrorCode.HR_006);
		}

		// 条件 UPDATE 与持久化上下文中的实体不同步，按 CAS 语义在 existing 基础上还原写入后的状态
		Map<String, Object> after = new LinkedHashMap<>(toJsonMap(existing));
		if (cmd.getShouldMinutes() != null) {
			after.put("shouldMinutes", cmd.getShouldMinutes());
		}
		if (cmd.getActualMinutes() != null) {
			after.put("actualMinutes", cmd.getActualMinutes());
		}
		if (cmd.getLateMinutes() != null) {
			after.put("lateMinutes", cmd.getLateMinutes());
		}
		if (cmd.getEarlyMinutes() != null) {
			after.put("earlyMinutes", cmd.getEarlyMinutes());
		}
		if (cmd.getAbsentFlag() != null) {
			after.put("absentFlag", cmd.getAbsentFlag());
		}
		if (cmd.getOvertimeMinutes() != null) {
			after.put("overtimeMinutes", cmd.getOvertimeMinutes());
		}
		after.put("source", SOURCE_MANUAL);
		after.put("remark", cmd.getRemark());
		recordAudit(ACTION_FIX, TARGET_ATTENDANCE, id, JSONUtil.toJsonStr(toJsonMap(existing)),
				JSONUtil.toJsonStr(after));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long patch(AttendancePatchCmd cmd) {
		Employee employee = employeeRepository.findById(cmd.getEmployeeId()).orElse(null);
		if (employee == null) {
			throw new BizException(ErrorCode.COMMON_404, "员工不存在");
		}

		AttendanceRecord record = new AttendanceRecord();
		record.setEmployeeId(cmd.getEmployeeId());
		record.setPunchTime(cmd.getPunchTime());
		record.setSource(RECORD_SOURCE_PATCH);
		attendanceRecordRepository.save(record);

		LocalDate workDate = cmd.getWorkDate() != null ? cmd.getWorkDate() : cmd.getPunchTime().toLocalDate();
		recalcDay(cmd.getEmployeeId(), workDate, SOURCE_PATCH);

		Map<String, Object> after = new LinkedHashMap<>();
		after.put("recordId", record.getId());
		after.put("employeeId", cmd.getEmployeeId());
		after.put("workDate", workDate.toString());
		after.put("punchTime", cmd.getPunchTime().toString());
		after.put("reason", cmd.getReason());
		recordAudit(ACTION_PATCH, TARGET_ATTENDANCE_RECORD, record.getId(), null, JSONUtil.toJsonStr(after));
		return record.getId();
	}

	@Override
	public List<AttendanceVO> mine(LocalDate startDate, LocalDate endDate) {
		Long empId = OperatorContext.currentEmpId();
		if (empId == null) {
			throw new BizException(ErrorCode.COMMON_401);
		}
		Specification<Attendance> spec = buildSpec(null, empId, startDate, endDate, null);
		List<Attendance> records = attendanceRepository.findAll(spec,
				Sort.by(Sort.Order.desc("workDate"), Sort.Order.desc("id")));
		return toVOList(records);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void recalcDay(Long employeeId, LocalDate workDate, int source) {
		Attendance existing = attendanceRepository.findFirstByEmployeeIdAndWorkDate(employeeId, workDate)
			.orElse(null);
		// 已算薪锁定的汇总不再覆盖
		if (existing != null && Integer.valueOf(LOCKED).equals(existing.getLockedFlag())) {
			return;
		}

		Employee employee = employeeRepository.findById(employeeId).orElse(null);
		if (employee == null) {
			return;
		}

		WorkSchedule schedule = workScheduleRepository.findFirstByEmployeeIdAndWorkDate(employeeId, workDate)
			.orElse(null);
		Shift shift = schedule == null || schedule.getShiftId() == null ? null
				: shiftRepository.findById(schedule.getShiftId()).orElse(null);
		LocalDateTime shiftStart = shiftStart(workDate, shift);
		LocalDateTime shiftEnd = shiftEnd(workDate, shift);
		int breakMinutes = shift == null || shift.getBreakMinutes() == null ? 0 : shift.getBreakMinutes();

		int shouldMinutes = shiftStart == null ? 0
				: (int) Math.max(0, Duration.between(shiftStart, shiftEnd).toMinutes() - breakMinutes);

		LocalDateTime windowStart = workDate.atStartOfDay();
		LocalDateTime windowEnd = shiftEnd != null && shiftEnd.toLocalDate().isAfter(workDate)
				? workDate.plusDays(1).atTime(23, 59, 59) : workDate.atTime(23, 59, 59);
		List<AttendanceRecord> punches = attendanceRecordRepository
			.findAllByEmployeeIdAndPunchTimeBetweenOrderByPunchTimeAscIdAsc(employeeId, windowStart, windowEnd);

		LocalDateTime firstPunch = punches.isEmpty() ? null : punches.get(0).getPunchTime();
		LocalDateTime lastPunch = punches.isEmpty() ? null : punches.get(punches.size() - 1).getPunchTime();
		int actualMinutes = 0;
		int lateMinutes = 0;
		int earlyMinutes = 0;
		int overtimeMinutes = 0;
		if (firstPunch != null) {
			actualMinutes = (int) Math.max(0, Duration.between(firstPunch, lastPunch).toMinutes() - breakMinutes);
			if (shiftStart != null) {
				lateMinutes = (int) Math.max(0, Duration.between(shiftStart, firstPunch).toMinutes());
				earlyMinutes = (int) Math.max(0, Duration.between(lastPunch, shiftEnd).toMinutes());
				overtimeMinutes = (int) Math.max(0, Duration.between(shiftEnd, lastPunch).toMinutes());
			}
		}

		// 旷工 = 有排班 + 无打卡 + 当日无已批准请假
		int absentFlag = 0;
		if (schedule != null && punches.isEmpty()) {
			long approved = leaveRequestRepository.count((root, query, cb) -> cb.and(
				cb.equal(root.get("employeeId"), employeeId),
				cb.equal(root.get("status"), LEAVE_APPROVED),
				cb.lessThan(root.get("startTime"), workDate.plusDays(1).atStartOfDay()),
				cb.greaterThan(root.get("endTime"), workDate.atStartOfDay())));
			absentFlag = approved == 0 ? 1 : 0;
		}

		if (existing == null) {
			Attendance created = new Attendance();
			created.setEmployeeId(employeeId);
			created.setStoreId(employee.getStoreId());
			created.setWorkDate(workDate);
			created.setShouldMinutes(shouldMinutes);
			created.setActualMinutes(actualMinutes);
			created.setLateMinutes(lateMinutes);
			created.setEarlyMinutes(earlyMinutes);
			created.setAbsentFlag(absentFlag);
			created.setOvertimeMinutes(overtimeMinutes);
			created.setLockedFlag(UNLOCKED);
			created.setSource(source);
			attendanceRepository.save(created);
			return;
		}

		existing.setShouldMinutes(shouldMinutes);
		existing.setActualMinutes(actualMinutes);
		existing.setLateMinutes(lateMinutes);
		existing.setEarlyMinutes(earlyMinutes);
		existing.setAbsentFlag(absentFlag);
		existing.setOvertimeMinutes(overtimeMinutes);
	}

	private Specification<Attendance> buildSpec(Long storeId, Long employeeId, LocalDate startDate,
			LocalDate endDate, Integer absentFlag) {
		DataScope scope = dataScopeHelper.resolve(OperatorContext.currentEmpId());
		Long effectiveStore = storeId;
		Long effectiveEmployee = employeeId;
		if (scope.isSelf()) {
			if (scope.empId() == null) {
				throw new BizException(ErrorCode.COMMON_401);
			}
			effectiveEmployee = scope.empId();
			effectiveStore = null;
		}
		else if (scope.isStore()) {
			effectiveStore = scope.storeId();
		}
		final Long store = effectiveStore;
		final Long employee = effectiveEmployee;
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (store != null) {
				predicates.add(cb.equal(root.get("storeId"), store));
			}
			if (employee != null) {
				predicates.add(cb.equal(root.get("employeeId"), employee));
			}
			if (startDate != null) {
				predicates.add(cb.greaterThanOrEqualTo(root.get("workDate"), startDate));
			}
			if (endDate != null) {
				predicates.add(cb.lessThanOrEqualTo(root.get("workDate"), endDate));
			}
			if (absentFlag != null) {
				predicates.add(cb.equal(root.get("absentFlag"), absentFlag));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};
	}

	private List<AttendanceVO> toVOList(List<Attendance> records) {
		if (records == null || records.isEmpty()) {
			return Collections.emptyList();
		}
		Set<Long> empIds = records.stream().map(Attendance::getEmployeeId).filter(Objects::nonNull)
			.collect(Collectors.toSet());
		Map<Long, Employee> employees = empIds.isEmpty() ? Collections.emptyMap()
				: employeeRepository.findAllById(empIds).stream()
					.collect(Collectors.toMap(Employee::getId, Function.identity(), (a, b) -> a));

		List<AttendanceVO> result = new ArrayList<>(records.size());
		for (Attendance record : records) {
			AttendanceVO vo = new AttendanceVO();
			vo.setId(record.getId());
			vo.setEmployeeId(record.getEmployeeId());
			Employee employee = employees.get(record.getEmployeeId());
			if (employee != null) {
				vo.setEmpNo(employee.getEmpNo());
				vo.setEmpName(employee.getEmpName());
			}
			vo.setStoreId(record.getStoreId());
			vo.setWorkDate(record.getWorkDate());
			vo.setShouldMinutes(record.getShouldMinutes());
			vo.setActualMinutes(record.getActualMinutes());
			vo.setLateMinutes(record.getLateMinutes());
			vo.setEarlyMinutes(record.getEarlyMinutes());
			vo.setAbsentFlag(record.getAbsentFlag());
			vo.setOvertimeMinutes(record.getOvertimeMinutes());
			vo.setLockedFlag(record.getLockedFlag());
			vo.setSource(record.getSource());
			result.add(vo);
		}
		return result;
	}

	private Employee findByEmpNo(String empNo) {
		return employeeRepository.findOne((root, query, cb) -> cb.equal(root.get("empNo"), empNo)).orElse(null);
	}

	private AttendanceImportResult.FailureItem failure(AttendanceImportItem item, ErrorCode errorCode, String message) {
		AttendanceImportResult.FailureItem failure = new AttendanceImportResult.FailureItem();
		failure.setEmployeeNo(item == null ? null : item.getEmployeeNo());
		failure.setPunchTime(item == null ? null : item.getPunchTime());
		failure.setCode(errorCode.getCode());
		failure.setMessage(message);
		return failure;
	}

	private LocalDateTime shiftStart(LocalDate workDate, Shift shift) {
		if (shift == null || shift.getStartTime() == null || shift.getEndTime() == null) {
			return null;
		}
		return workDate.atTime(shift.getStartTime());
	}

	private LocalDateTime shiftEnd(LocalDate workDate, Shift shift) {
		if (shift == null || shift.getStartTime() == null || shift.getEndTime() == null) {
			return null;
		}
		LocalDateTime end = workDate.atTime(shift.getEndTime());
		boolean crossDay = Integer.valueOf(1).equals(shift.getCrossDay())
				|| !shift.getEndTime().isAfter(shift.getStartTime());
		return crossDay ? end.plusDays(1) : end;
	}

	private long nullToZero(Integer value) {
		return value == null ? 0L : value;
	}

	private Map<String, Object> toJsonMap(Attendance record) {
		Map<String, Object> json = new LinkedHashMap<>();
		if (record == null) {
			return json;
		}
		json.put("id", record.getId());
		json.put("employeeId", record.getEmployeeId());
		json.put("workDate", record.getWorkDate());
		json.put("shouldMinutes", record.getShouldMinutes());
		json.put("actualMinutes", record.getActualMinutes());
		json.put("lateMinutes", record.getLateMinutes());
		json.put("earlyMinutes", record.getEarlyMinutes());
		json.put("absentFlag", record.getAbsentFlag());
		json.put("overtimeMinutes", record.getOvertimeMinutes());
		json.put("lockedFlag", record.getLockedFlag());
		json.put("source", record.getSource());
		return json;
	}

	private void recordAudit(String action, String targetType, Long targetId, String beforeJson, String afterJson) {
		OperationLogCmd cmd = new OperationLogCmd();
		cmd.setOperatorEmpId(OperatorContext.currentEmpId());
		cmd.setOperatorType(OPERATOR_TYPE_EMPLOYEE);
		cmd.setModule(MODULE_HR);
		cmd.setAction(action);
		cmd.setTargetType(targetType);
		cmd.setTargetId(targetId);
		cmd.setBeforeJson(beforeJson);
		cmd.setAfterJson(afterJson);
		operationLogService.record(cmd);
	}

	private record DayKey(Long employeeId, LocalDate workDate) {
	}

}