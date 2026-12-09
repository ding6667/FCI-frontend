package com.fci.employee.service.impl;

import cn.hutool.json.JSONUtil;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.dto.ApprovalSubmitCmd;
import com.fci.employee.dto.LeaveBalanceVO;
import com.fci.employee.dto.LeaveSubmitCmd;
import com.fci.employee.dto.LeaveVO;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.entity.Employee;
import com.fci.employee.entity.LeaveBalance;
import com.fci.employee.entity.LeaveRequest;
import com.fci.employee.entity.Shift;
import com.fci.employee.entity.WorkSchedule;
import com.fci.employee.repository.ApprovalRecordRepository;
import com.fci.employee.repository.EmployeeRepository;
import com.fci.employee.repository.LeaveBalanceRepository;
import com.fci.employee.repository.LeaveRequestRepository;
import com.fci.employee.repository.ShiftRepository;
import com.fci.employee.repository.WorkScheduleRepository;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.service.ApprovalService;
import com.fci.employee.service.DataScopeHelper;
import com.fci.employee.service.DataScopeHelper.DataScope;
import com.fci.employee.service.LeaveService;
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

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 请假服务实现，规则口径见 hr-phase2-design.md §4.4。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class LeaveServiceImpl implements LeaveService {

	private static final Set<String> LEAVE_TYPES = Set.of("ANNUAL", "SICK", "PERSONAL", "MARRIAGE", "FUNERAL",
			"MATERNITY", "COMPENSATORY");

	private static final String LEAVE_ANNUAL = "ANNUAL";

	private static final int STATUS_PENDING = 0;

	private static final int STATUS_APPROVED = 1;

	private static final int STATUS_REJECTED = 2;

	private static final int STATUS_CANCELLED = 3;

	private static final int SCHEDULE_PUBLISHED = 1;

	private static final int SCHEDULE_LOCKED = 2;

	private static final int APPROVAL_REJECTED = 2;

	private static final int SYNC_BATCH_SIZE = 200;

	private static final String BIZ_TYPE_LEAVE = "LEAVE";

	private static final String PERM_HR_LEAVE = "hr:leave";

	private static final String MODULE_HR = "HR";

	private static final String TARGET_LEAVE = "LEAVE";

	private static final String ACTION_SUBMIT = "LEAVE_SUBMIT";

	private static final String ACTION_CANCEL = "LEAVE_CANCEL";

	private static final String ACTION_SYNC = "LEAVE_SYNC";

	private static final String LEAVE_NO_PREFIX = "LV";

	private static final DateTimeFormatter LEAVE_NO_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final BigDecimal HALF_HOUR = new BigDecimal("0.5");

	private static final int OPERATOR_TYPE_EMPLOYEE = 1;

	private static final int OPERATOR_TYPE_SYSTEM = 3;

	private final LeaveRequestRepository leaveRequestRepository;

	private final LeaveBalanceRepository leaveBalanceRepository;

	private final WorkScheduleRepository workScheduleRepository;

	private final ShiftRepository shiftRepository;

	private final EmployeeRepository employeeRepository;

	private final ApprovalRecordRepository approvalRecordRepository;

	private final ApprovalService approvalService;

	private final DataScopeHelper dataScopeHelper;

	private final OperationLogService operationLogService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public LeaveVO submit(LeaveSubmitCmd cmd) {
		Long current = OperatorContext.currentEmpId();
		Long target = cmd.getEmployeeId() == null ? current : cmd.getEmployeeId();
		if (target == null) {
			throw new BizException(ErrorCode.COMMON_401);
		}
		if (!Objects.equals(target, current) && !OperatorContext.hasPermission(PERM_HR_LEAVE)) {
			throw new BizException(ErrorCode.COMMON_403);
		}

		Employee employee = employeeRepository.findById(target).orElse(null);
		if (employee == null) {
			throw new BizException(ErrorCode.COMMON_404, "员工不存在");
		}
		String leaveType = cmd.getLeaveType() == null ? null : cmd.getLeaveType().trim().toUpperCase();
		if (!LEAVE_TYPES.contains(leaveType)) {
			throw new BizException(ErrorCode.COMMON_400, "请假类型不合法");
		}
		LocalDateTime start = cmd.getStartTime();
		LocalDateTime end = cmd.getEndTime();
		if (start == null || end == null || !start.isBefore(end)) {
			throw new BizException(ErrorCode.COMMON_400, "请假起止时间不合法");
		}

		BigDecimal durationHours = calcDurationHours(target, start, end);
		if (durationHours.compareTo(BigDecimal.ZERO) <= 0) {
			throw new BizException(ErrorCode.COMMON_400, "请假时长必须大于 0");
		}
		if (LEAVE_ANNUAL.equals(leaveType)) {
			checkAnnualBalance(target, start.getYear(), durationHours);
		}
		checkScheduleConflict(target, start, end);

		LeaveRequest leave = new LeaveRequest();
		leave.setEmployeeId(target);
		leave.setLeaveType(leaveType);
		leave.setStartTime(start);
		leave.setEndTime(end);
		leave.setDurationHours(durationHours);
		leave.setReason(cmd.getReason());
		leave.setAttachment(cmd.getAttachment());
		leave.setStatus(STATUS_PENDING);
		leave = leaveRequestRepository.save(leave);

		String leaveNo = LEAVE_NO_PREFIX + LocalDate.now().format(LEAVE_NO_DATE_FORMAT)
				+ String.format("%06d", leave.getId());
		ApprovalSubmitCmd approvalCmd = new ApprovalSubmitCmd();
		approvalCmd.setBizType(BIZ_TYPE_LEAVE);
		approvalCmd.setBizId(leave.getId());
		approvalCmd.setBizNo(leaveNo);
		approvalCmd.setApplyEmpId(target);
		approvalCmd.setApplyAmount(BigDecimal.ZERO);
		approvalCmd.setSnapshotJson(buildSnapshot(leave));
		String approvalNo = approvalService.submit(approvalCmd);
		leave.setApprovalNo(approvalNo);

		recordAudit(ACTION_SUBMIT, leave.getId(), null, JSONUtil.toJsonStr(toJsonMap(leave)),
				OperatorContext.currentEmpId(), OPERATOR_TYPE_EMPLOYEE);
		return toVO(leave, employee.getEmpName());
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void cancel(Long id) {
		LeaveRequest leave = id == null ? null : leaveRequestRepository.findById(id).orElse(null);
		if (leave == null) {
			throw new BizException(ErrorCode.COMMON_404, "请假单不存在");
		}
		Long current = OperatorContext.currentEmpId();
		if (!Objects.equals(leave.getEmployeeId(), current) && !OperatorContext.hasPermission(PERM_HR_LEAVE)) {
			throw new BizException(ErrorCode.COMMON_403);
		}

		int rows = leaveRequestRepository.updateStatusIfCurrent(id, STATUS_CANCELLED, STATUS_PENDING);
		if (rows == 0) {
			throw new BizException(ErrorCode.COMMON_409, "仅待审请假单可撤销");
		}

		Map<String, Object> after = new LinkedHashMap<>(toJsonMap(leave));
		after.put("status", STATUS_CANCELLED);
		recordAudit(ACTION_CANCEL, id, JSONUtil.toJsonStr(toJsonMap(leave)), JSONUtil.toJsonStr(after),
				OperatorContext.currentEmpId(), OPERATOR_TYPE_EMPLOYEE);
	}

	@Override
	public PageResult<LeaveVO> pageLeaves(Long employeeId, Long storeId, Integer status, LocalDate startDate,
			LocalDate endDate, long current, long size) {
		DataScope scope = dataScopeHelper.resolve(OperatorContext.currentEmpId());
		Long effectiveEmployee = employeeId;
		Long effectiveStore = storeId;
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

		List<Long> storeEmployeeIds = null;
		if (effectiveStore != null) {
			storeEmployeeIds = employeeRepository.findAllByStoreId(effectiveStore)
				.stream()
				.map(Employee::getId)
				.toList();
			if (storeEmployeeIds.isEmpty()) {
				return PageResult.empty(current, size);
			}
		}

		final Long employeeFilter = effectiveEmployee;
		final List<Long> storeFilter = storeEmployeeIds;
		final Integer statusFilter = status;
		final LocalDate startFilter = startDate;
		final LocalDate endFilter = endDate;
		Specification<LeaveRequest> spec = (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (employeeFilter != null) {
				predicates.add(cb.equal(root.get("employeeId"), employeeFilter));
			}
			if (storeFilter != null) {
				predicates.add(root.get("employeeId").in(storeFilter));
			}
			if (statusFilter != null) {
				predicates.add(cb.equal(root.get("status"), statusFilter));
			}
			if (startFilter != null) {
				predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), startFilter.atStartOfDay()));
			}
			if (endFilter != null) {
				predicates.add(cb.lessThanOrEqualTo(root.get("startTime"), endFilter.atTime(23, 59, 59)));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};

		Pageable pageable = PageRequest.of((int) Math.max(current - 1, 0), (int) (size <= 0 ? 10 : size),
				Sort.by(Sort.Direction.DESC, "id"));
		Page<LeaveRequest> page = leaveRequestRepository.findAll(spec, pageable);
		return PageResult.of(toVOList(page.getContent()), page.getTotalElements(), current, size);
	}

	@Override
	public List<LeaveBalanceVO> balance(Long employeeId, Integer year) {
		Long current = OperatorContext.currentEmpId();
		Long target = employeeId == null ? current : employeeId;
		if (target == null) {
			throw new BizException(ErrorCode.COMMON_401);
		}
		if (!Objects.equals(target, current) && !OperatorContext.hasPermission(PERM_HR_LEAVE)) {
			throw new BizException(ErrorCode.COMMON_403);
		}

		int queryYear = year == null ? LocalDate.now().getYear() : year;
		List<LeaveBalance> balances = leaveBalanceRepository
			.findAllByEmployeeIdAndYearOrderByLeaveTypeAsc(target, queryYear);

		List<LeaveBalanceVO> result = new ArrayList<>(balances.size());
		for (LeaveBalance balance : balances) {
			LeaveBalanceVO vo = new LeaveBalanceVO();
			vo.setId(balance.getId());
			vo.setEmployeeId(balance.getEmployeeId());
			vo.setLeaveType(balance.getLeaveType());
			vo.setYear(balance.getYear());
			vo.setTotalHours(nullToZero(balance.getTotalHours()));
			vo.setUsedHours(nullToZero(balance.getUsedHours()));
			vo.setAvailableHours(vo.getTotalHours().subtract(vo.getUsedHours()));
			result.add(vo);
		}
		return result;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int syncApproval() {
		List<LeaveRequest> pending = leaveRequestRepository.findAllByStatusAndApprovalNoIsNotNullOrderByIdAsc(
				STATUS_PENDING, PageRequest.of(0, SYNC_BATCH_SIZE));

		int changed = 0;
		for (LeaveRequest leave : pending) {
			if (approvalService.checkApproved(BIZ_TYPE_LEAVE, leave.getId())) {
				int rows = leaveRequestRepository.updateStatusIfCurrent(leave.getId(), STATUS_APPROVED, STATUS_PENDING);
				if (rows > 0) {
					deductBalance(leave);
					recordSyncAudit(leave, STATUS_APPROVED);
					changed++;
				}
			}
			else if (isApprovalRejected(leave.getId())) {
				int rows = leaveRequestRepository.updateStatusIfCurrent(leave.getId(), STATUS_REJECTED, STATUS_PENDING);
				if (rows > 0) {
					recordSyncAudit(leave, STATUS_REJECTED);
					changed++;
				}
			}
		}
		return changed;
	}

	private void checkAnnualBalance(Long employeeId, int year, BigDecimal durationHours) {
		LeaveBalance balance = findBalance(employeeId, LEAVE_ANNUAL, year);
		BigDecimal available = balance == null ? BigDecimal.ZERO
				: nullToZero(balance.getTotalHours()).subtract(nullToZero(balance.getUsedHours()));
		if (available.compareTo(durationHours) < 0) {
			throw new BizException(ErrorCode.HR_004);
		}
	}

	private void checkScheduleConflict(Long employeeId, LocalDateTime start, LocalDateTime end) {
		List<WorkSchedule> schedules = workScheduleRepository
			.findAllByEmployeeIdAndWorkDateBetweenOrderByWorkDateAsc(employeeId, start.toLocalDate(), end.toLocalDate());
		for (WorkSchedule schedule : schedules) {
			if (!Objects.equals(schedule.getStatus(), SCHEDULE_PUBLISHED)
					&& !Objects.equals(schedule.getStatus(), SCHEDULE_LOCKED)) {
				continue;
			}
			Shift shift = schedule.getShiftId() == null ? null
					: shiftRepository.findById(schedule.getShiftId()).orElse(null);
			LocalDateTime windowStart = shiftStart(schedule.getWorkDate(), shift);
			LocalDateTime windowEnd = shiftEnd(schedule.getWorkDate(), shift);
			if (windowStart == null || windowEnd == null) {
				windowStart = schedule.getWorkDate().atStartOfDay();
				windowEnd = schedule.getWorkDate().plusDays(1).atStartOfDay();
			}
			if (start.isBefore(windowEnd) && end.isAfter(windowStart)) {
				throw new BizException(ErrorCode.HR_005);
			}
		}
	}

	/**
	 * 时长口径：同日按自然小时，跨天按每日班次窗口累加，统一向上取 0.5h。
	 */
	private BigDecimal calcDurationHours(Long employeeId, LocalDateTime start, LocalDateTime end) {
		if (start.toLocalDate().equals(end.toLocalDate())) {
			return roundUpHalfHours(Duration.between(start, end).toMinutes());
		}
		BigDecimal total = BigDecimal.ZERO;
		for (LocalDate day = start.toLocalDate(); !day.isAfter(end.toLocalDate()); day = day.plusDays(1)) {
			LocalDateTime dayStart = day.atStartOfDay();
			LocalDateTime dayEnd = day.plusDays(1).atStartOfDay();
			LocalDateTime from = start.isAfter(dayStart) ? start : dayStart;
			LocalDateTime to = end.isBefore(dayEnd) ? end : dayEnd;
			if (!from.isBefore(to)) {
				continue;
			}
			WorkSchedule schedule = workScheduleRepository.findFirstByEmployeeIdAndWorkDate(employeeId, day)
				.orElse(null);
			Shift shift = schedule == null || schedule.getShiftId() == null ? null
					: shiftRepository.findById(schedule.getShiftId()).orElse(null);
			LocalDateTime shiftStart = shiftStart(day, shift);
			LocalDateTime shiftEnd = shiftEnd(day, shift);
			if (shiftStart != null && shiftEnd != null) {
				from = from.isAfter(shiftStart) ? from : shiftStart;
				to = to.isBefore(shiftEnd) ? to : shiftEnd;
				if (!from.isBefore(to)) {
					continue;
				}
			}
			total = total.add(roundUpHalfHours(Duration.between(from, to).toMinutes()));
		}
		return total;
	}

	private BigDecimal roundUpHalfHours(long minutes) {
		if (minutes <= 0) {
			return BigDecimal.ZERO;
		}
		long halfHourUnits = (minutes + 29) / 30;
		return new BigDecimal(halfHourUnits).multiply(HALF_HOUR);
	}

	private void deductBalance(LeaveRequest leave) {
		if (leave.getDurationHours() == null || leave.getStartTime() == null) {
			return;
		}
		LeaveBalance balance = findBalance(leave.getEmployeeId(), leave.getLeaveType(),
				leave.getStartTime().getYear());
		if (balance == null) {
			// 无余额档案（如病假/事假）不建账、不扣减
			return;
		}
		leaveBalanceRepository.incrementUsedHours(balance.getId(), leave.getDurationHours());
	}

	private LeaveBalance findBalance(Long employeeId, String leaveType, int year) {
		return leaveBalanceRepository.findFirstByEmployeeIdAndLeaveTypeAndYear(employeeId, leaveType, year)
			.orElse(null);
	}

	private boolean isApprovalRejected(Long leaveId) {
		return approvalRecordRepository.existsByBizTypeAndBizIdAndApproveResult(BIZ_TYPE_LEAVE, leaveId,
				APPROVAL_REJECTED);
	}

	private List<LeaveVO> toVOList(List<LeaveRequest> records) {
		if (records == null || records.isEmpty()) {
			return Collections.emptyList();
		}
		Set<Long> empIds = records.stream().map(LeaveRequest::getEmployeeId).filter(Objects::nonNull)
			.collect(Collectors.toSet());
		Map<Long, Employee> employees = empIds.isEmpty() ? Collections.emptyMap()
				: employeeRepository.findAllById(empIds).stream()
					.collect(Collectors.toMap(Employee::getId, Function.identity(), (a, b) -> a));

		List<LeaveVO> result = new ArrayList<>(records.size());
		for (LeaveRequest leave : records) {
			Employee employee = employees.get(leave.getEmployeeId());
			result.add(toVO(leave, employee == null ? null : employee.getEmpName()));
		}
		return result;
	}

	private LeaveVO toVO(LeaveRequest leave, String empName) {
		LeaveVO vo = new LeaveVO();
		vo.setId(leave.getId());
		vo.setEmployeeId(leave.getEmployeeId());
		vo.setEmpName(empName);
		vo.setLeaveType(leave.getLeaveType());
		vo.setStartTime(leave.getStartTime());
		vo.setEndTime(leave.getEndTime());
		vo.setDurationHours(leave.getDurationHours());
		vo.setReason(leave.getReason());
		vo.setAttachment(leave.getAttachment());
		vo.setApprovalNo(leave.getApprovalNo());
		vo.setStatus(leave.getStatus());
		vo.setCreateTime(leave.getCreateTime());
		return vo;
	}

	private String buildSnapshot(LeaveRequest leave) {
		return JSONUtil.toJsonStr(toJsonMap(leave));
	}

	private Map<String, Object> toJsonMap(LeaveRequest leave) {
		Map<String, Object> json = new LinkedHashMap<>();
		if (leave == null) {
			return json;
		}
		json.put("id", leave.getId());
		json.put("employeeId", leave.getEmployeeId());
		json.put("leaveType", leave.getLeaveType());
		json.put("startTime", leave.getStartTime());
		json.put("endTime", leave.getEndTime());
		json.put("durationHours", leave.getDurationHours());
		json.put("reason", leave.getReason());
		json.put("status", leave.getStatus());
		json.put("approvalNo", leave.getApprovalNo());
		return json;
	}

	private void recordSyncAudit(LeaveRequest leave, int status) {
		Map<String, Object> after = new LinkedHashMap<>(toJsonMap(leave));
		after.put("status", status);
		recordAudit(ACTION_SYNC, leave.getId(), JSONUtil.toJsonStr(toJsonMap(leave)),
				JSONUtil.toJsonStr(after), null, OPERATOR_TYPE_SYSTEM);
	}

	private void recordAudit(String action, Long targetId, String beforeJson, String afterJson, Long operatorEmpId,
			int operatorType) {
		OperationLogCmd cmd = new OperationLogCmd();
		cmd.setOperatorEmpId(operatorEmpId);
		cmd.setOperatorType(operatorType);
		cmd.setModule(MODULE_HR);
		cmd.setAction(action);
		cmd.setTargetType(TARGET_LEAVE);
		cmd.setTargetId(targetId);
		cmd.setBeforeJson(beforeJson);
		cmd.setAfterJson(afterJson);
		operationLogService.record(cmd);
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

	private BigDecimal nullToZero(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

}