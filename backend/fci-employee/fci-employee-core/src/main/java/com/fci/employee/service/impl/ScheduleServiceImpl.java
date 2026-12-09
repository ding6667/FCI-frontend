package com.fci.employee.service.impl;

import cn.hutool.json.JSONUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.config.HrProperties;
import com.fci.employee.constant.EmployeeConstants;
import com.fci.employee.dto.BatchResult;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.dto.ScheduleBatchCmd;
import com.fci.employee.dto.ScheduleCopyCmd;
import com.fci.employee.dto.ScheduleItemCmd;
import com.fci.employee.dto.ScheduleVO;
import com.fci.employee.entity.Employee;
import com.fci.employee.entity.Shift;
import com.fci.employee.entity.WorkSchedule;
import com.fci.employee.repository.EmployeeCertificateRepository;
import com.fci.employee.repository.EmployeeRepository;
import com.fci.employee.repository.ShiftRepository;
import com.fci.employee.repository.WorkScheduleRepository;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.service.DataScopeHelper;
import com.fci.employee.service.OperationLogService;
import com.fci.employee.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 周排班实现（hr-phase2-design.md §4.2、§6）。
 *
 * <p>
 * 保存/发布校验逐条进行：在职、有效健康证、当日无重复、连续工作不超上限、周工时不超上限、
 * 班次同店且启用；批量保存单条失败不阻断整批。
 * </p>
 *
 * @author fci
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl implements ScheduleService {

	private static final String MODULE_HR = "HR";

	private static final String TARGET_SCHEDULE = "SCHEDULE";

	private static final int OPERATOR_TYPE_EMPLOYEE = 1;

	private static final int SCHEDULE_DRAFT = 0;

	private static final int SCHEDULE_PUBLISHED = 1;

	private static final int SCHEDULE_LOCKED = 2;

	private static final int SHIFT_ENABLED = 1;

	private static final String CERT_TYPE_HEALTH = "HEALTH";

	private static final int MAX_RANGE_DAYS = 31;

	private final WorkScheduleRepository workScheduleRepository;

	private final ShiftRepository shiftRepository;

	private final EmployeeRepository employeeRepository;

	private final EmployeeCertificateRepository employeeCertificateRepository;

	private final DataScopeHelper dataScopeHelper;

	private final OperationLogService operationLogService;

	private final HrProperties hrProperties;

	@Override
	public List<ScheduleVO> list(Long storeId, LocalDate startDate, LocalDate endDate) {
		validateRange(startDate, endDate);
		Long empId = OperatorContext.currentEmpId();
		Long effectiveStore = storeId;
		Long selfEmpId = null;
		if (empId != null) {
			DataScopeHelper.DataScope scope = dataScopeHelper.resolve(empId);
			if (scope.isAll()) {
				effectiveStore = storeId;
			}
			else if (scope.isStore()) {
				effectiveStore = scope.storeId();
			}
			else {
				selfEmpId = empId;
			}
		}
		List<WorkSchedule> schedules;
		if (selfEmpId != null) {
			schedules = workScheduleRepository
				.findAllByEmployeeIdAndWorkDateBetweenOrderByWorkDateAsc(selfEmpId, startDate, endDate);
		}
		else if (effectiveStore != null) {
			schedules = workScheduleRepository.findAllByStoreIdAndWorkDateBetween(effectiveStore, startDate, endDate);
		}
		else {
			schedules = workScheduleRepository.findAll()
				.stream()
				.filter(schedule -> !schedule.getWorkDate().isBefore(startDate)
						&& !schedule.getWorkDate().isAfter(endDate))
				.collect(Collectors.toList());
		}
		schedules.sort(Comparator.comparing(WorkSchedule::getWorkDate)
			.thenComparing(WorkSchedule::getEmployeeId));
		return toVOs(schedules);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public BatchResult batchSave(ScheduleBatchCmd cmd, Long operatorEmpId) {
		assertStoreWritable(cmd.getStoreId());
		BatchResult result = new BatchResult();
		if (cmd.getItems() == null || cmd.getItems().isEmpty()) {
			return result;
		}
		ScheduleContext context = buildContext(cmd.getItems());
		Map<Long, Set<LocalDate>> batchDays = new HashMap<>();
		Map<String, Integer> batchWeeklyMinutes = new HashMap<>();
		List<WorkSchedule> pending = new ArrayList<>();
		for (ScheduleItemCmd item : cmd.getItems()) {
			try {
				int minutes = checkRules(cmd.getStoreId(), item, context, null, batchDays, batchWeeklyMinutes);
				batchDays.computeIfAbsent(item.getEmployeeId(), key -> new HashSet<>()).add(item.getWorkDate());
				batchWeeklyMinutes.merge(weekKey(item.getEmployeeId(), item.getWorkDate()), minutes, Integer::sum);
				pending.add(newSchedule(cmd.getStoreId(), item));
			}
			catch (BizException ex) {
				result.addFailure(item.getEmployeeId(), item.getWorkDate(), ex.getCode(), ex.getMessage());
			}
			catch (RuntimeException ex) {
				log.warn("批量排班单条校验异常 employeeId={} workDate={}", item.getEmployeeId(), item.getWorkDate(), ex);
				result.addFailure(item.getEmployeeId(), item.getWorkDate(), ErrorCode.COMMON_500.getCode(),
						"排班保存失败");
			}
		}
		for (WorkSchedule schedule : pending) {
			try {
				workScheduleRepository.save(schedule);
				result.setSuccessCount(result.getSuccessCount() + 1);
			}
			catch (DataIntegrityViolationException ex) {
				// 唯一键 (employee_id, work_date) 兜底：并发下转为当日重复
				result.addFailure(schedule.getEmployeeId(), schedule.getWorkDate(), ErrorCode.HR_001.getCode(),
						ErrorCode.HR_001.getMessage());
			}
		}
		Map<String, Object> summary = new LinkedHashMap<>();
		summary.put("successCount", result.getSuccessCount());
		summary.put("failureCount", result.getFailures().size());
		recordAudit(operatorEmpId, "SCHEDULE_BATCH", cmd.getStoreId(), null, JSONUtil.toJsonStr(summary));
		return result;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public BatchResult copyWeek(ScheduleCopyCmd cmd, Long operatorEmpId) {
		assertStoreWritable(cmd.getStoreId());
		LocalDate from = cmd.getFromWeekStart();
		LocalDate to = cmd.getToWeekStart();
		if (from == null || to == null) {
			throw new BizException(ErrorCode.COMMON_400, "周起始日期不能为空");
		}
		List<WorkSchedule> source = workScheduleRepository
			.findAllByStoreIdAndWorkDateBetween(cmd.getStoreId(), from, from.plusDays(6));

		long offsetDays = ChronoUnit.DAYS.between(from, to);
		List<ScheduleItemCmd> items = new ArrayList<>(source.size());
		for (WorkSchedule origin : source) {
			ScheduleItemCmd item = new ScheduleItemCmd();
			item.setEmployeeId(origin.getEmployeeId());
			item.setWorkDate(origin.getWorkDate().plusDays(offsetDays));
			item.setShiftId(origin.getShiftId());
			items.add(item);
		}
		ScheduleBatchCmd batch = new ScheduleBatchCmd();
		batch.setStoreId(cmd.getStoreId());
		batch.setItems(items);
		return batchSave(batch, operatorEmpId);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void publish(Long id, Long operatorEmpId) {
		WorkSchedule schedule = requireSchedule(id);
		assertStoreWritable(schedule.getStoreId());
		if (!Integer.valueOf(SCHEDULE_DRAFT).equals(schedule.getStatus())) {
			throw new BizException(ErrorCode.COMMON_400, "仅草稿状态排班可发布");
		}
		ScheduleItemCmd item = new ScheduleItemCmd();
		item.setEmployeeId(schedule.getEmployeeId());
		item.setWorkDate(schedule.getWorkDate());
		item.setShiftId(schedule.getShiftId());
		ScheduleContext context = buildContext(List.of(item));
		checkRules(schedule.getStoreId(), item, context, id, new HashMap<Long, Set<LocalDate>>(), new HashMap<>());

		String beforeJson = JSONUtil.toJsonStr(schedule);
		schedule.setStatus(SCHEDULE_PUBLISHED);
		schedule.setPublishedBy(operatorEmpId);
		schedule.setPublishedTime(LocalDateTime.now());
		recordAudit(operatorEmpId, "SCHEDULE_PUBLISH", id, beforeJson, null);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void lock(Long id, Long operatorEmpId) {
		WorkSchedule schedule = requireSchedule(id);
		assertStoreWritable(schedule.getStoreId());
		if (!Integer.valueOf(SCHEDULE_PUBLISHED).equals(schedule.getStatus())) {
			throw new BizException(ErrorCode.COMMON_400, "仅已发布排班可锁定");
		}
		String beforeJson = JSONUtil.toJsonStr(schedule);
		schedule.setStatus(SCHEDULE_LOCKED);
		recordAudit(operatorEmpId, "SCHEDULE_LOCK", id, beforeJson, null);
	}

	@Override
	public List<ScheduleVO> mine(LocalDate startDate, LocalDate endDate) {
		validateRange(startDate, endDate);
		Long empId = OperatorContext.currentEmpId();
		if (empId == null) {
			throw new BizException(ErrorCode.COMMON_401);
		}
		List<WorkSchedule> schedules = workScheduleRepository
			.findAllByEmployeeIdAndWorkDateBetweenOrderByWorkDateAsc(empId, startDate, endDate);
		return toVOs(schedules);
	}

	/**
	 * 逐条排班规则校验，通过返回该班次有效时长（分钟）。
	 *
	 * @param storeId 目标门店
	 * @param item 排班条目
	 * @param context 批次预加载上下文（班次/员工缓存）
	 * @param excludeId 校验时排除的排班ID（发布自身时传入）
	 * @param batchEmpDate 本批次已通过的员工+日期键
	 * @param batchWeeklyMinutes 本批次已累计的员工+周工时
	 * @return 班次有效时长（分钟）
	 */
	private int checkRules(Long storeId, ScheduleItemCmd item, ScheduleContext context, Long excludeId,
			Map<Long, Set<LocalDate>> batchDays, Map<String, Integer> batchWeeklyMinutes) {
		Long empId = item.getEmployeeId();
		LocalDate workDate = item.getWorkDate();
		Long shiftId = item.getShiftId();
		if (empId == null || workDate == null || shiftId == null) {
			throw new BizException(ErrorCode.COMMON_400, "员工、日期与班次不能为空");
		}

		Shift shift = context.shifts().computeIfAbsent(shiftId,
				key -> shiftRepository.findById(key).orElse(null));
		if (shift == null || !Integer.valueOf(SHIFT_ENABLED).equals(shift.getStatus())
				|| !Objects.equals(storeId, shift.getStoreId())) {
			throw new BizException(ErrorCode.HR_002, "班次不存在、已停用或不属于本门店");
		}

		Employee employee = context.employees().computeIfAbsent(empId,
				key -> employeeRepository.findById(key).orElse(null));
		if (employee == null) {
			throw new BizException(ErrorCode.COMMON_404, "员工不存在");
		}
		if (!Integer.valueOf(EmployeeConstants.STATUS_ACTIVE).equals(employee.getStatus())) {
			throw new BizException(ErrorCode.HR_002, "员工非在职，不能排班");
		}
		if (!hasValidHealthCert(employee, workDate)) {
			throw new BizException(ErrorCode.HR_003);
		}
		if (batchDays.getOrDefault(empId, Set.of()).contains(workDate)
				|| existsOtherSchedule(empId, workDate, excludeId)) {
			throw new BizException(ErrorCode.HR_001);
		}
		if (worksConsecutiveTooLong(empId, workDate, batchDays)) {
			throw new BizException(ErrorCode.HR_002, "连续工作超过" + hrProperties.getMaxConsecutiveDays() + "天，不能排班");
		}

		int minutes = shiftMinutes(shift);
		int maxMinutes = hrProperties.getWeekMaxHours() * 60;
		LocalDate monday = workDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
		LocalDate sunday = monday.plusDays(6);
		int weeklyUsed = dbWeeklyMinutes(empId, monday, sunday, context.shifts(), excludeId);
		int batchUsed = batchWeeklyMinutes.getOrDefault(weekKey(empId, workDate), 0);
		if (weeklyUsed + batchUsed + minutes > maxMinutes) {
			throw new BizException(ErrorCode.HR_002, "周工时超过" + hrProperties.getWeekMaxHours() + "小时，不能排班");
		}
		return minutes;
	}

	/**
	 * 有效健康证：证件表有 HEALTH 且 validTo>=workDate 视为有效；证件表无 HEALTH 记录时回退员工表到期日。
	 */
	private boolean hasValidHealthCert(Employee employee, LocalDate workDate) {
		long validCert = employeeCertificateRepository.countByEmployeeIdAndCertTypeAndValidToGreaterThanEqual(
				employee.getId(), CERT_TYPE_HEALTH, workDate);
		if (validCert > 0) {
			return true;
		}
		long healthCerts = employeeCertificateRepository.countByEmployeeIdAndCertType(employee.getId(),
				CERT_TYPE_HEALTH);
		if (healthCerts == 0) {
			return employee.getHealthCertExpire() != null && !employee.getHealthCertExpire().isBefore(workDate);
		}
		return false;
	}

	private boolean existsOtherSchedule(Long empId, LocalDate workDate, Long excludeId) {
		if (excludeId != null) {
			return workScheduleRepository.existsByEmployeeIdAndWorkDateAndIdNot(empId, workDate, excludeId);
		}
		return workScheduleRepository.existsByEmployeeIdAndWorkDate(empId, workDate);
	}

	/**
	 * 连续工作天数校验：合并库内已有排班（前后窗口）与本批次已接受日期，计算经过排班日的连续工作段长度，
	 * 超过上限则拒绝。这样既覆盖历史排班，也覆盖同批次内连续排 7 天的情况。
	 */
	private boolean worksConsecutiveTooLong(Long empId, LocalDate workDate, Map<Long, Set<LocalDate>> batchDays) {
		int limit = hrProperties.getMaxConsecutiveDays();
		Set<LocalDate> days = new HashSet<>();
		workScheduleRepository
			.findAllByEmployeeIdAndWorkDateBetweenOrderByWorkDateAsc(empId, workDate.minusDays(limit),
					workDate.plusDays(limit))
			.forEach(schedule -> days.add(schedule.getWorkDate()));
		days.addAll(batchDays.getOrDefault(empId, Set.of()));
		days.add(workDate);

		int run = 1;
		LocalDate cursor = workDate.minusDays(1);
		while (days.contains(cursor)) {
			run++;
			cursor = cursor.minusDays(1);
		}
		cursor = workDate.plusDays(1);
		while (days.contains(cursor)) {
			run++;
			cursor = cursor.plusDays(1);
		}
		return run > limit;
	}

	private int dbWeeklyMinutes(Long empId, LocalDate monday, LocalDate sunday, Map<Long, Shift> shiftCache,
			Long excludeId) {
		List<WorkSchedule> schedules = workScheduleRepository
			.findAllByEmployeeIdAndWorkDateBetweenOrderByWorkDateAsc(empId, monday, sunday);
		int sum = 0;
		for (WorkSchedule schedule : schedules) {
			if (excludeId != null && excludeId.equals(schedule.getId())) {
				continue;
			}
			Shift shift = shiftCache.computeIfAbsent(schedule.getShiftId(),
					key -> shiftRepository.findById(key).orElse(null));
			if (shift != null) {
				sum += shiftMinutes(shift);
			}
		}
		return sum;
	}

	/**
	 * 班次有效时长（分钟）：结束早于开始视为跨天，扣除休息时长。
	 */
	private int shiftMinutes(Shift shift) {
		if (shift.getStartTime() == null || shift.getEndTime() == null) {
			return 0;
		}
		int start = shift.getStartTime().toSecondOfDay() / 60;
		int end = shift.getEndTime().toSecondOfDay() / 60;
		if (end <= start) {
			end += 24 * 60;
		}
		int breakMinutes = shift.getBreakMinutes() == null ? 0 : shift.getBreakMinutes();
		return Math.max(0, end - start - breakMinutes);
	}

	private ScheduleContext buildContext(List<ScheduleItemCmd> items) {
		Set<Long> shiftIds = items.stream()
			.map(ScheduleItemCmd::getShiftId)
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		Set<Long> empIds = items.stream()
			.map(ScheduleItemCmd::getEmployeeId)
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		Map<Long, Shift> shifts = new HashMap<>();
		if (!shiftIds.isEmpty()) {
			shiftRepository.findAllById(shiftIds).forEach(shift -> shifts.put(shift.getId(), shift));
		}
		Map<Long, Employee> employees = new HashMap<>();
		if (!empIds.isEmpty()) {
			employeeRepository.findAllById(empIds).forEach(employee -> employees.put(employee.getId(), employee));
		}
		return new ScheduleContext(shifts, employees);
	}

	private WorkSchedule newSchedule(Long storeId, ScheduleItemCmd item) {
		WorkSchedule schedule = new WorkSchedule();
		schedule.setStoreId(storeId);
		schedule.setEmployeeId(item.getEmployeeId());
		schedule.setWorkDate(item.getWorkDate());
		schedule.setShiftId(item.getShiftId());
		schedule.setStatus(SCHEDULE_DRAFT);
		return schedule;
	}

	private WorkSchedule requireSchedule(Long id) {
		WorkSchedule schedule = id == null ? null : workScheduleRepository.findById(id).orElse(null);
		if (schedule == null) {
			throw new BizException(ErrorCode.COMMON_404, "排班不存在");
		}
		return schedule;
	}

	private void validateRange(LocalDate startDate, LocalDate endDate) {
		if (startDate == null || endDate == null) {
			throw new BizException(ErrorCode.COMMON_400, "开始日期与结束日期不能为空");
		}
		if (startDate.isAfter(endDate)) {
			throw new BizException(ErrorCode.COMMON_400, "开始日期不能晚于结束日期");
		}
		if (ChronoUnit.DAYS.between(startDate, endDate) + 1 > MAX_RANGE_DAYS) {
			throw new BizException(ErrorCode.COMMON_400, "查询区间不能超过31天");
		}
	}

	private void assertStoreWritable(Long storeId) {
		Long empId = OperatorContext.currentEmpId();
		if (empId == null) {
			return;
		}
		DataScopeHelper.DataScope scope = dataScopeHelper.resolve(empId);
		if (!scope.isAll() && !Objects.equals(storeId, scope.storeId())) {
			throw new BizException(ErrorCode.COMMON_403, "无权操作该门店排班");
		}
	}


	private String weekKey(Long empId, LocalDate workDate) {
		LocalDate monday = workDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
		return empId + "#" + monday;
	}

	private List<ScheduleVO> toVOs(List<WorkSchedule> schedules) {
		if (schedules.isEmpty()) {
			return List.of();
		}
		Set<Long> shiftIds = schedules.stream()
			.map(WorkSchedule::getShiftId)
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		Set<Long> empIds = schedules.stream()
			.map(WorkSchedule::getEmployeeId)
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		Map<Long, Shift> shiftMap = new HashMap<>();
		if (!shiftIds.isEmpty()) {
			shiftRepository.findAllById(shiftIds).forEach(shift -> shiftMap.put(shift.getId(), shift));
		}
		Map<Long, Employee> empMap = new HashMap<>();
		if (!empIds.isEmpty()) {
			employeeRepository.findAllById(empIds).forEach(employee -> empMap.put(employee.getId(), employee));
		}
		List<ScheduleVO> result = new ArrayList<>(schedules.size());
		for (WorkSchedule schedule : schedules) {
			ScheduleVO vo = new ScheduleVO();
			vo.setId(schedule.getId());
			vo.setStoreId(schedule.getStoreId());
			vo.setEmployeeId(schedule.getEmployeeId());
			vo.setWorkDate(schedule.getWorkDate());
			vo.setShiftId(schedule.getShiftId());
			vo.setStatus(schedule.getStatus());
			vo.setRemark(schedule.getRemark());
			vo.setPublishedTime(schedule.getPublishedTime());
			vo.setCreateTime(schedule.getCreateTime());
			Employee employee = empMap.get(schedule.getEmployeeId());
			if (employee != null) {
				vo.setEmpName(employee.getEmpName());
			}
			Shift shift = shiftMap.get(schedule.getShiftId());
			if (shift != null) {
				vo.setShiftCode(shift.getShiftCode());
				vo.setShiftName(shift.getShiftName());
				vo.setStartTime(shift.getStartTime());
				vo.setEndTime(shift.getEndTime());
			}
			result.add(vo);
		}
		return result;
	}

	private void recordAudit(Long operatorEmpId, String action, Long targetId, String beforeJson, String afterJson) {
		OperationLogCmd cmd = new OperationLogCmd();
		cmd.setOperatorEmpId(operatorEmpId);
		cmd.setOperatorType(OPERATOR_TYPE_EMPLOYEE);
		cmd.setModule(MODULE_HR);
		cmd.setAction(action);
		cmd.setTargetType(TARGET_SCHEDULE);
		cmd.setTargetId(targetId);
		cmd.setBeforeJson(beforeJson);
		cmd.setAfterJson(afterJson);
		operationLogService.record(cmd);
	}

	/**
	 * 批次预加载上下文：班次与员工缓存，减少逐条查询。
	 */
	private record ScheduleContext(Map<Long, Shift> shifts, Map<Long, Employee> employees) {
	}

}