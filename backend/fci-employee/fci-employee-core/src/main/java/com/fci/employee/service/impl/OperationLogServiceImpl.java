package com.fci.employee.service.impl;

import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.dto.OperationLogQuery;
import com.fci.employee.dto.OperationLogVO;
import com.fci.employee.dto.PageData;
import com.fci.employee.entity.OperationLog;
import com.fci.employee.repository.OperationLogRepository;
import com.fci.employee.service.OperationLogService;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作审计实现，契约见 C-LOG@1。
 *
 * @author employee-system
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperationLogServiceImpl implements OperationLogService {

	private static final int DEFAULT_OPERATOR_TYPE = 1;

	private final OperationLogRepository operationLogRepository;

	@Override
	public void record(OperationLogCmd cmd) {
		if (cmd == null) {
			return;
		}
		try {
			OperationLog entity = new OperationLog();
			entity.setOperatorEmpId(cmd.getOperatorEmpId());
			entity.setOperatorType(cmd.getOperatorType() == null ? DEFAULT_OPERATOR_TYPE : cmd.getOperatorType());
			entity.setModule(cmd.getModule());
			entity.setAction(cmd.getAction());
			entity.setTargetType(cmd.getTargetType());
			entity.setTargetId(cmd.getTargetId());
			entity.setBeforeJson(cmd.getBeforeJson());
			entity.setAfterJson(cmd.getAfterJson());
			entity.setClientIp(isNotBlank(cmd.getClientIp()) ? cmd.getClientIp() : resolveClientIp());
			operationLogRepository.save(entity);
		}
		catch (Exception ex) {
			// 审计降级：流水写入失败不得影响主业务，仅记录错误日志
			log.error("操作审计写入失败 module={} action={} targetType={} targetId={}", cmd.getModule(), cmd.getAction(),
					cmd.getTargetType(), cmd.getTargetId(), ex);
		}
	}

	@Override
	public PageData<OperationLogVO> pageLogs(OperationLogQuery query) {
		OperationLogQuery condition = query == null ? new OperationLogQuery() : query;
		LocalDateTime start = parseStart(condition.getStartTime());
		LocalDateTime end = parseEnd(condition.getEndTime());

		Specification<OperationLog> spec = (root, cq, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (isNotBlank(condition.getModule())) {
				predicates.add(cb.equal(root.get("module"), condition.getModule()));
			}
			if (isNotBlank(condition.getAction())) {
				predicates.add(cb.equal(root.get("action"), condition.getAction()));
			}
			if (isNotBlank(condition.getTargetType())) {
				predicates.add(cb.equal(root.get("targetType"), condition.getTargetType()));
			}
			if (condition.getTargetId() != null) {
				predicates.add(cb.equal(root.get("targetId"), condition.getTargetId()));
			}
			if (start != null) {
				predicates.add(cb.greaterThanOrEqualTo(root.get("createTime"), start));
			}
			if (end != null) {
				predicates.add(cb.lessThanOrEqualTo(root.get("createTime"), end));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};

		Pageable base = condition.toPageable();
		Pageable pageable = PageRequest.of(base.getPageNumber(), base.getPageSize(),
				Sort.by(Sort.Order.desc("createTime"), Sort.Order.desc("id")));
		Page<OperationLog> page = operationLogRepository.findAll(spec, pageable);
		return PageData.of(page, this::toVO);
	}

	private OperationLogVO toVO(OperationLog source) {
		OperationLogVO vo = new OperationLogVO();
		vo.setId(source.getId());
		vo.setOperatorEmpId(source.getOperatorEmpId());
		vo.setOperatorType(source.getOperatorType());
		vo.setModule(source.getModule());
		vo.setAction(source.getAction());
		vo.setTargetType(source.getTargetType());
		vo.setTargetId(source.getTargetId());
		vo.setBeforeJson(source.getBeforeJson());
		vo.setAfterJson(source.getAfterJson());
		vo.setClientIp(source.getClientIp());
		vo.setCreateTime(source.getCreateTime());
		return vo;
	}

	/**
	 * 起始时间：日期型入参取当日 00:00:00。
	 */
	private LocalDateTime parseStart(String text) {
		if (isBlank(text)) {
			return null;
		}
		String value = text.trim();
		try {
			return value.length() == 10 ? LocalDate.parse(value).atStartOfDay()
					: LocalDateTime.parse(value.replace(' ', 'T'));
		}
		catch (RuntimeException ex) {
			throw new IllegalArgumentException("startTime 格式应为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss: " + text, ex);
		}
	}

	/**
	 * 结束时间：日期型入参取当日 23:59:59，保证按天查询包含整天。
	 */
	private LocalDateTime parseEnd(String text) {
		if (isBlank(text)) {
			return null;
		}
		String value = text.trim();
		try {
			return value.length() == 10 ? LocalDate.parse(value).atTime(LocalTime.of(23, 59, 59))
					: LocalDateTime.parse(value.replace(' ', 'T'));
		}
		catch (RuntimeException ex) {
			throw new IllegalArgumentException("endTime 格式应为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss: " + text, ex);
		}
	}

	private static boolean isBlank(String text) {
		return text == null || text.isBlank();
	}

	private static boolean isNotBlank(String text) {
		return !isBlank(text);
	}

	private String resolveClientIp() {
		RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
		if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
			return null;
		}
		HttpServletRequest request = servletAttributes.getRequest();
		String[] headers = { "X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP" };
		for (String header : headers) {
			String value = request.getHeader(header);
			if (isNotBlank(value) && !"unknown".equalsIgnoreCase(value)) {
				int comma = value.indexOf(',');
				return (comma > 0 ? value.substring(0, comma) : value).trim();
			}
		}
		return request.getRemoteAddr();
	}

}