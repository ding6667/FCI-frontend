package com.fci.fin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.fin.constant.FinConstants;
import com.fci.fin.constant.FinErrors;
import com.fci.fin.dto.ReconDtos.CreditUsedVO;
import com.fci.fin.dto.ReconDtos.MarkDiffCmd;
import com.fci.fin.dto.ReconDtos.MatchResultVO;
import com.fci.fin.dto.ReconDtos.MatchSummaryVO;
import com.fci.fin.dto.ReconDtos.PlatformBillLine;
import com.fci.fin.dto.ReconDtos.ReconImportCmd;
import com.fci.fin.dto.ReconDtos.ReconQuery;
import com.fci.fin.dto.ReconDtos.ReconVO;
import com.fci.fin.entity.Payment;
import com.fci.fin.entity.Reconciliation;
import com.fci.fin.mapper.PaymentMapper;
import com.fci.fin.mapper.ReconciliationMapper;
import com.fci.fin.service.ReconciliationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 对账实现：账单先完整落地再匹配（BR-27），匹配要素＝平台流水号/订单号 ＋ 金额（±0.01）＋ 时间窗（±30 分钟）。
 */
@Service
@RequiredArgsConstructor
public class ReconciliationServiceImpl implements ReconciliationService {

	private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private final ReconciliationMapper reconciliationMapper;

	private final PaymentMapper paymentMapper;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int importPlatformBill(ReconImportCmd cmd) {
		int imported = 0;
		int lineNo = 0;
		for (PlatformBillLine line : cmd.getLines()) {
			lineNo++;
			String reconNo = "RE" + cmd.getReconDate().format(DATE_FMT) + cmd.getChannel() + String.format("%04d", lineNo);
			Long exists = reconciliationMapper.selectCount(Wrappers.<Reconciliation>lambdaQuery()
				.eq(Reconciliation::getReconNo, reconNo));
			if (exists != null && exists > 0) {
				continue;
			}
			Reconciliation row = new Reconciliation();
			row.setReconNo(reconNo);
			row.setReconDate(cmd.getReconDate());
			row.setChannel(cmd.getChannel());
			row.setPlatformId(line.getPlatformId());
			row.setStoreId(line.getStoreId() == null ? 0L : line.getStoreId());
			row.setOrderNo(line.getOrderNo());
			row.setPlatformTradeNo(line.getPlatformTradeNo());
			row.setTradeTime(line.getTradeTime());
			row.setPlatformAmount(line.getAmount());
			row.setPlatformFee(line.getFee() == null ? BigDecimal.ZERO : line.getFee());
			row.setSystemAmount(BigDecimal.ZERO);
			row.setDiffAmount(BigDecimal.ZERO);
			row.setMatchStatus(FinConstants.MATCH_PENDING);
			row.setIdempotentFlag(0);
			row.setCreditLimitHit(0);
			reconciliationMapper.insert(row);
			imported++;
		}
		return imported;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public MatchResultVO matchOne(Long reconId) {
		Reconciliation recon = reconciliationMapper.selectById(reconId);
		if (recon == null) {
			throw new BizException(FinErrors.REC_002, FinErrors.REC_UNMATCHED);
		}
		if (recon.getMatchStatus() != FinConstants.MATCH_PENDING) {
			return toMatchResult(recon);
		}
		Payment payment = findPayment(recon);
		LocalDateTime now = LocalDateTime.now();
		if (payment == null) {
			reconciliationMapper.update(null, Wrappers.<Reconciliation>lambdaUpdate()
				.eq(Reconciliation::getId, reconId)
				.eq(Reconciliation::getMatchStatus, FinConstants.MATCH_PENDING)
				.set(Reconciliation::getMatchStatus, FinConstants.MATCH_PLATFORM_ONLY)
				.set(Reconciliation::getDiffAmount, recon.getPlatformAmount())
				.set(Reconciliation::getPoolEnterTime, now));
			recon.setMatchStatus(FinConstants.MATCH_PLATFORM_ONLY);
			recon.setDiffAmount(recon.getPlatformAmount());
			recon.setPoolEnterTime(now);
			return toMatchResult(recon);
		}
		BigDecimal diff = recon.getPlatformAmount().subtract(payment.getPayAmount());
		boolean amountOk = diff.abs().compareTo(FinConstants.AMOUNT_TOLERANCE) <= 0;
		boolean timeOk = withinWindow(recon.getTradeTime(), payment.getRequestTime());
		if (!amountOk || !timeOk) {
			reconciliationMapper.update(null, Wrappers.<Reconciliation>lambdaUpdate()
				.eq(Reconciliation::getId, reconId)
				.eq(Reconciliation::getMatchStatus, FinConstants.MATCH_PENDING)
				.set(Reconciliation::getMatchStatus,
						amountOk ? FinConstants.MATCH_PLATFORM_ONLY : FinConstants.MATCH_AMOUNT_DIFF)
				.set(Reconciliation::getSystemAmount, payment.getPayAmount())
				.set(Reconciliation::getDiffAmount, diff)
				.set(Reconciliation::getPoolEnterTime, now));
			recon.setMatchStatus(amountOk ? FinConstants.MATCH_PLATFORM_ONLY : FinConstants.MATCH_AMOUNT_DIFF);
			recon.setSystemAmount(payment.getPayAmount());
			recon.setDiffAmount(diff);
			recon.setPoolEnterTime(now);
			return toMatchResult(recon);
		}
		int rows = reconciliationMapper.update(null, Wrappers.<Reconciliation>lambdaUpdate()
			.eq(Reconciliation::getId, reconId)
			.eq(Reconciliation::getMatchStatus, FinConstants.MATCH_PENDING)
			.set(Reconciliation::getMatchStatus, FinConstants.MATCH_MATCHED)
			.set(Reconciliation::getOrderId, payment.getOrderId())
			.set(Reconciliation::getSystemAmount, payment.getPayAmount())
			.set(Reconciliation::getDiffAmount, diff)
			.set(Reconciliation::getMatchMethod, FinConstants.MATCH_METHOD_TRIPLE)
			.set(Reconciliation::getTimeWindowMinutes, FinConstants.MATCH_TIME_WINDOW_MINUTES)
			.set(Reconciliation::getResolveTime, now));
		if (rows > 0) {
			paymentMapper.update(null, Wrappers.<Payment>lambdaUpdate()
				.eq(Payment::getId, payment.getId())
				.set(Payment::getReconStatus, FinConstants.RECON_STATUS_FLAT));
		}
		recon.setMatchStatus(FinConstants.MATCH_MATCHED);
		recon.setOrderId(payment.getOrderId());
		recon.setSystemAmount(payment.getPayAmount());
		recon.setDiffAmount(diff);
		recon.setMatchMethod(FinConstants.MATCH_METHOD_TRIPLE);
		recon.setTimeWindowMinutes(FinConstants.MATCH_TIME_WINDOW_MINUTES);
		recon.setResolveTime(now);
		return toMatchResult(recon);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public MatchSummaryVO autoMatch(LocalDate reconDate, String channel) {
		List<Reconciliation> pendings = reconciliationMapper.selectList(Wrappers.<Reconciliation>lambdaQuery()
			.eq(Reconciliation::getReconDate, reconDate)
			.eq(StringUtils.hasText(channel), Reconciliation::getChannel, channel)
			.eq(Reconciliation::getMatchStatus, FinConstants.MATCH_PENDING));
		MatchSummaryVO summary = new MatchSummaryVO();
		summary.setReconDate(reconDate);
		for (Reconciliation pending : pendings) {
			try {
				matchOne(pending.getId());
			}
			catch (BizException ignored) {
				// 单条失败不影响整批
			}
		}
		List<Reconciliation> rows = reconciliationMapper.selectList(Wrappers.<Reconciliation>lambdaQuery()
			.eq(Reconciliation::getReconDate, reconDate)
			.eq(StringUtils.hasText(channel), Reconciliation::getChannel, channel));
		summary.setTotal(rows.size());
		summary.setMatched(rows.stream()
			.filter(r -> r.getMatchStatus() != null && r.getMatchStatus() == FinConstants.MATCH_MATCHED)
			.count());
		summary.setPlatformOnly(rows.stream()
			.filter(r -> r.getMatchStatus() != null && r.getMatchStatus() == FinConstants.MATCH_PLATFORM_ONLY)
			.count());
		summary.setSystemOnly(rows.stream()
			.filter(r -> r.getMatchStatus() != null && r.getMatchStatus() == FinConstants.MATCH_SYSTEM_ONLY)
			.count());
		summary.setAmountDiff(rows.stream()
			.filter(r -> r.getMatchStatus() != null && r.getMatchStatus() == FinConstants.MATCH_AMOUNT_DIFF)
			.count());
		summary.setPendingPoolCount(rows.stream()
			.filter(r -> r.getResolveTime() == null && r.getMatchStatus() != null
					&& (r.getMatchStatus() == FinConstants.MATCH_PLATFORM_ONLY
							|| r.getMatchStatus() == FinConstants.MATCH_SYSTEM_ONLY
							|| r.getMatchStatus() == FinConstants.MATCH_AMOUNT_DIFF))
			.count());
		return summary;
	}

	@Override
	public ReconVO markDiff(Long reconId, MarkDiffCmd cmd, Long handlerEmpId) {
		Reconciliation recon = reconciliationMapper.selectById(reconId);
		if (recon == null) {
			throw new BizException(FinErrors.REC_002, FinErrors.REC_UNMATCHED);
		}
		if (recon.getMatchStatus() == null || recon.getMatchStatus() < FinConstants.MATCH_PLATFORM_ONLY
				|| recon.getMatchStatus() > FinConstants.MATCH_AMOUNT_DIFF) {
			throw new BizException(FinErrors.REC_002, "仅单边/金额不符的差异行可处置");
		}
		// TODO(跨模块): diffType=2/3 需补账时调 PaymentService 幂等补记流水并置 idempotent_flag=1
		reconciliationMapper.update(null, Wrappers.<Reconciliation>lambdaUpdate()
			.eq(Reconciliation::getId, reconId)
			.set(Reconciliation::getMatchStatus, cmd.getDiffType())
			.set(Reconciliation::getResolveTime, LocalDateTime.now())
			.set(Reconciliation::getHandlerEmpId, handlerEmpId)
			.set(Reconciliation::getRemark, cmd.getRemark()));
		return toVO(reconciliationMapper.selectById(reconId));
	}

	@Override
	public CreditUsedVO creditLimitUsed(String channel) {
		LocalDateTime since = LocalDateTime.now().minusDays(FinConstants.CREDIT_WINDOW_DAYS);
		List<Map<String, Object>> rows = reconciliationMapper.selectMaps(Wrappers.<Reconciliation>query()
			.select("COALESCE(SUM(platform_amount), 0) AS total")
			.eq("channel", channel)
			.in("match_status", FinConstants.MATCH_PLATFORM_ONLY, FinConstants.MATCH_CREDIT)
			.isNull("resolve_time")
			.ge("create_time", since));
		BigDecimal used = BigDecimal.ZERO;
		if (!rows.isEmpty() && rows.get(0).get("total") != null) {
			used = new BigDecimal(rows.get(0).get("total").toString());
		}
		CreditUsedVO vo = new CreditUsedVO();
		vo.setChannel(channel);
		vo.setUsedAmount(used);
		vo.setWindowDays(FinConstants.CREDIT_WINDOW_DAYS);
		return vo;
	}

	@Override
	public PageResult<ReconVO> page(ReconQuery query) {
		Page<Reconciliation> page = reconciliationMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()),
				Wrappers.<Reconciliation>lambdaQuery()
					.eq(query.getReconDate() != null, Reconciliation::getReconDate, query.getReconDate())
					.eq(StringUtils.hasText(query.getChannel()), Reconciliation::getChannel, query.getChannel())
					.eq(query.getMatchStatus() != null, Reconciliation::getMatchStatus, query.getMatchStatus())
					.eq(StringUtils.hasText(query.getOrderNo()), Reconciliation::getOrderNo, query.getOrderNo())
					.orderByDesc(Reconciliation::getId));
		List<ReconVO> records = page.getRecords().stream().map(this::toVO).toList();
		return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
	}

	private Payment findPayment(Reconciliation recon) {
		if (StringUtils.hasText(recon.getPlatformTradeNo())) {
			Payment byTradeNo = paymentMapper.selectOne(Wrappers.<Payment>lambdaQuery()
				.eq(Payment::getPlatformTradeNo, recon.getPlatformTradeNo())
				.last("LIMIT 1"));
			if (byTradeNo != null) {
				return byTradeNo;
			}
		}
		if (StringUtils.hasText(recon.getOrderNo())) {
			// TODO(跨模块): 订单号→订单ID 属订单域；演示口径下 orderNo 直接承载 payNo
			return paymentMapper.selectOne(Wrappers.<Payment>lambdaQuery()
				.eq(Payment::getPayNo, recon.getOrderNo())
				.last("LIMIT 1"));
		}
		return null;
	}

	private boolean withinWindow(LocalDateTime tradeTime, LocalDateTime requestTime) {
		if (tradeTime == null || requestTime == null) {
			return true;
		}
		long minutes = Math.abs(Duration.between(requestTime, tradeTime).toMinutes());
		return minutes <= FinConstants.MATCH_TIME_WINDOW_MINUTES;
	}

	private MatchResultVO toMatchResult(Reconciliation recon) {
		MatchResultVO vo = new MatchResultVO();
		vo.setReconId(recon.getId());
		vo.setMatched(recon.getMatchStatus() != null && recon.getMatchStatus() == FinConstants.MATCH_MATCHED);
		vo.setOrderId(recon.getOrderId());
		vo.setMatchMethod(recon.getMatchMethod());
		vo.setDiffAmount(recon.getDiffAmount());
		vo.setMatchStatus(recon.getMatchStatus());
		return vo;
	}

	private ReconVO toVO(Reconciliation recon) {
		ReconVO vo = new ReconVO();
		vo.setId(recon.getId());
		vo.setReconNo(recon.getReconNo());
		vo.setReconDate(recon.getReconDate());
		vo.setChannel(recon.getChannel());
		vo.setPlatformTradeNo(recon.getPlatformTradeNo());
		vo.setStoreId(recon.getStoreId());
		vo.setOrderId(recon.getOrderId());
		vo.setOrderNo(recon.getOrderNo());
		vo.setTradeTime(recon.getTradeTime());
		vo.setPlatformAmount(recon.getPlatformAmount());
		vo.setSystemAmount(recon.getSystemAmount());
		vo.setPlatformFee(recon.getPlatformFee());
		vo.setDiffAmount(recon.getDiffAmount());
		vo.setMatchStatus(recon.getMatchStatus());
		vo.setMatchMethod(recon.getMatchMethod());
		vo.setTimeWindowMinutes(recon.getTimeWindowMinutes());
		vo.setIdempotentFlag(recon.getIdempotentFlag());
		vo.setPoolEnterTime(recon.getPoolEnterTime());
		vo.setResolveTime(recon.getResolveTime());
		vo.setHandlerEmpId(recon.getHandlerEmpId());
		vo.setCreditLimitHit(recon.getCreditLimitHit());
		vo.setRemark(recon.getRemark());
		return vo;
	}

}
