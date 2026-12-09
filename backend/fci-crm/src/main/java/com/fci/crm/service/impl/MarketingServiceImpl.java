package com.fci.crm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.crm.constant.CrmConstants;
import com.fci.crm.constant.CrmErrors;
import com.fci.crm.dto.CouponDtos.CouponIssueCmd;
import com.fci.crm.dto.MarketingDtos.CrowdPreviewCmd;
import com.fci.crm.dto.MarketingDtos.OutreachStatsVO;
import com.fci.crm.dto.MarketingDtos.OutreachTaskCreateCmd;
import com.fci.crm.dto.MarketingDtos.OutreachTaskQuery;
import com.fci.crm.dto.MarketingDtos.OutreachTaskVO;
import com.fci.crm.dto.MarketingDtos.ReceiptReportCmd;
import com.fci.crm.dto.MarketingDtos.TagAssignCmd;
import com.fci.crm.dto.MarketingDtos.TagCreateCmd;
import com.fci.crm.dto.MarketingDtos.TagVO;
import com.fci.crm.entity.MemberTag;
import com.fci.crm.entity.OutreachReceipt;
import com.fci.crm.entity.OutreachTask;
import com.fci.crm.entity.Tag;
import com.fci.crm.mapper.MemberTagMapper;
import com.fci.crm.mapper.OutreachReceiptMapper;
import com.fci.crm.mapper.OutreachTaskMapper;
import com.fci.crm.mapper.TagMapper;
import com.fci.crm.security.OperatorContext;
import com.fci.crm.service.CouponService;
import com.fci.crm.service.MarketingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 标签与触达实现。
 *
 * <p>人群圈选支持按标签（取最新计算日期的快照）或指定会员；实际短信/推送发送依赖外部通道，
 * 当前以回执上报接口模拟通道回调，见 docs/crm-module.md。</p>
 */
@Service
@RequiredArgsConstructor
public class MarketingServiceImpl implements MarketingService {

	private static final DateTimeFormatter TASK_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private final TagMapper tagMapper;

	private final MemberTagMapper memberTagMapper;

	private final OutreachTaskMapper outreachTaskMapper;

	private final OutreachReceiptMapper outreachReceiptMapper;

	private final CouponService couponService;

	private final ObjectMapper objectMapper;

	@Override
	public TagVO createTag(TagCreateCmd cmd) {
		Long exists = tagMapper.selectCount(Wrappers.<Tag>lambdaQuery().eq(Tag::getTagCode, cmd.getTagCode()));
		if (exists != null && exists > 0) {
			throw new BizException(CrmErrors.MKT_001, "标签编码已存在");
		}
		Tag tag = new Tag();
		tag.setTagCode(cmd.getTagCode());
		tag.setTagName(cmd.getTagName());
		tag.setTagType(cmd.getTagType());
		tag.setCalcRuleJson(cmd.getCalcRuleJson());
		tag.setRefreshFreq(cmd.getRefreshFreq());
		tag.setSource(cmd.getSource());
		tag.setStatus(cmd.getStatus() == null ? 1 : cmd.getStatus());
		tagMapper.insert(tag);
		return toVO(tag);
	}

	@Override
	public PageResult<TagVO> pageTags(long current, long size, Integer status) {
		Page<Tag> page = tagMapper.selectPage(new Page<>(current, size),
				Wrappers.<Tag>lambdaQuery()
					.eq(status != null, Tag::getStatus, status)
					.orderByDesc(Tag::getId));
		return PageResult.of(page.getRecords().stream().map(this::toVO).toList(),
				page.getTotal(), page.getCurrent(), page.getSize());
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int assignTags(TagAssignCmd cmd) {
		Tag tag = tagMapper.selectById(cmd.getTagId());
		if (tag == null) {
			throw new BizException(CrmErrors.MKT_001, "标签不存在");
		}
		LocalDate today = LocalDate.now();
		int affected = 0;
		for (Long memberId : cmd.getMemberIds()) {
			MemberTag existing = memberTagMapper.selectOne(Wrappers.<MemberTag>lambdaQuery()
				.eq(MemberTag::getMemberId, memberId)
				.eq(MemberTag::getTagId, cmd.getTagId())
				.eq(MemberTag::getCalcDate, today)
				.last("LIMIT 1"));
			if (existing != null) {
				MemberTag update = new MemberTag();
				update.setId(existing.getId());
				update.setTagValue(cmd.getTagValue());
				update.setScore(cmd.getScore());
				memberTagMapper.updateById(update);
			}
			else {
				MemberTag row = new MemberTag();
				row.setMemberId(memberId);
				row.setTagId(cmd.getTagId());
				row.setTagValue(cmd.getTagValue());
				row.setScore(cmd.getScore());
				row.setCalcDate(today);
				row.setSource(StringUtils.hasText(cmd.getSource()) ? cmd.getSource() : "MANUAL");
				memberTagMapper.insert(row);
			}
			affected++;
		}
		return affected;
	}

	@Override
	public long previewCrowd(CrowdPreviewCmd cmd) {
		return resolveCrowdMemberIds(cmd.getCrowdType(), cmd.getTagId(), cmd.getCrowdJson()).size();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public OutreachTaskVO createTask(OutreachTaskCreateCmd cmd) {
		if ("TAG".equalsIgnoreCase(cmd.getCrowdType())) {
			if (cmd.getTagId() == null || tagMapper.selectById(cmd.getTagId()) == null) {
				throw new BizException(CrmErrors.MKT_001, "标签不存在");
			}
		}
		else if (!StringUtils.hasText(cmd.getCrowdJson())) {
			throw new BizException(CrmErrors.MKT_001, "指定人群需提供 crowdJson");
		}
		// TODO(跨模块): 预算超限调 fci-employee 审批中心提交审批单；返回 approvalId 后置为待执行
		OutreachTask task = new OutreachTask();
		task.setTaskNo("OT" + LocalDateTime.now().format(TASK_FMT) + System.currentTimeMillis() % 1000);
		task.setTaskName(cmd.getTaskName());
		task.setCrowdType(cmd.getCrowdType());
		task.setTagId(cmd.getTagId());
		task.setCrowdJson(cmd.getCrowdJson());
		task.setMemberCount((int) resolveCrowdMemberIds(cmd.getCrowdType(), cmd.getTagId(), cmd.getCrowdJson()).size());
		task.setChannel(cmd.getChannel());
		task.setCouponId(cmd.getCouponId());
		task.setTemplateContent(cmd.getTemplateContent());
		task.setPlanTime(cmd.getPlanTime());
		task.setBudgetAmount(cmd.getBudgetAmount());
		task.setOperatorEmpId(OperatorContext.currentEmpId());
		task.setStatus(CrmConstants.TASK_PENDING);
		outreachTaskMapper.insert(task);
		return toVO(task);
	}

	@Override
	public OutreachTaskVO getTask(Long taskId) {
		return toVO(requireTask(taskId));
	}

	@Override
	public PageResult<OutreachTaskVO> pageTasks(OutreachTaskQuery query) {
		Page<OutreachTask> page = outreachTaskMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()),
				Wrappers.<OutreachTask>lambdaQuery()
					.like(StringUtils.hasText(query.getTaskName()), OutreachTask::getTaskName, query.getTaskName())
					.eq(StringUtils.hasText(query.getChannel()), OutreachTask::getChannel, query.getChannel())
					.eq(query.getStatus() != null, OutreachTask::getStatus, query.getStatus())
					.orderByDesc(OutreachTask::getId));
		return PageResult.of(page.getRecords().stream().map(this::toVO).toList(),
				page.getTotal(), page.getCurrent(), page.getSize());
	}

	/**
	 * 启动任务：圈定人群生成待发送回执，任务置为执行中；真实发送由外部通道完成并回调。
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public OutreachTaskVO startTask(Long taskId) {
		OutreachTask task = requireTask(taskId);
		if (task.getStatus() != CrmConstants.TASK_PENDING) {
			throw new BizException(CrmErrors.MKT_006, "任务状态不允许启动");
		}
		List<Long> memberIds = resolveCrowdMemberIds(task.getCrowdType(), task.getTagId(), task.getCrowdJson());
		for (Long memberId : memberIds) {
			Long exists = outreachReceiptMapper.selectCount(Wrappers.<OutreachReceipt>lambdaQuery()
				.eq(OutreachReceipt::getTaskId, taskId)
				.eq(OutreachReceipt::getMemberId, memberId));
			if (exists != null && exists > 0) {
				continue;
			}
			OutreachReceipt receipt = new OutreachReceipt();
			receipt.setTaskId(taskId);
			receipt.setMemberId(memberId);
			receipt.setSendStatus(CrmConstants.RECEIPT_PENDING);
			receipt.setCouponReceivedFlag(0);
			outreachReceiptMapper.insert(receipt);
		}
		if (task.getCouponId() != null) {
			// TODO(跨模块): 逐会员发券失败应重试，当前忽略限领等业务异常，仅发券不阻塞触达
			try {
				CouponIssueCmd issue = new CouponIssueCmd();
				issue.setCouponId(task.getCouponId());
				issue.setMemberIds(memberIds);
				issue.setChannel("MKT");
				couponService.issue(issue);
			}
			catch (BizException ignored) {
				// 限领/售罄不阻断任务
			}
		}
		outreachTaskMapper.update(null, Wrappers.<OutreachTask>lambdaUpdate()
			.eq(OutreachTask::getId, taskId)
			.eq(OutreachTask::getStatus, CrmConstants.TASK_PENDING)
			.set(OutreachTask::getStatus, CrmConstants.TASK_RUNNING)
			.set(OutreachTask::getMemberCount, memberIds.size()));
		return toVO(requireTask(taskId));
	}

	@Override
	public OutreachTaskVO finishTask(Long taskId) {
		OutreachTask task = requireTask(taskId);
		if (task.getStatus() == CrmConstants.TASK_DONE) {
			return toVO(task);
		}
		if (task.getStatus() != CrmConstants.TASK_RUNNING) {
			throw new BizException(CrmErrors.MKT_006, "任务未在执行中");
		}
		outreachTaskMapper.update(null, Wrappers.<OutreachTask>lambdaUpdate()
			.eq(OutreachTask::getId, taskId)
			.set(OutreachTask::getStatus, CrmConstants.TASK_DONE));
		return toVO(requireTask(taskId));
	}

	@Override
	public OutreachStatsVO taskStats(Long taskId) {
		requireTask(taskId);
		List<OutreachReceipt> receipts = outreachReceiptMapper.selectList(
				Wrappers.<OutreachReceipt>lambdaQuery().eq(OutreachReceipt::getTaskId, taskId));
		OutreachStatsVO stats = new OutreachStatsVO();
		stats.setTaskId(taskId);
		stats.setTotal(receipts.size());
		stats.setSent(receipts.stream()
			.filter(r -> r.getSendStatus() != null && r.getSendStatus() == CrmConstants.RECEIPT_SENT)
			.count());
		stats.setFailed(receipts.stream()
			.filter(r -> r.getSendStatus() != null && r.getSendStatus() == CrmConstants.RECEIPT_FAILED)
			.count());
		stats.setArrived(receipts.stream().filter(r -> r.getArriveTime() != null).count());
		stats.setClicked(receipts.stream().filter(r -> r.getClickTime() != null).count());
		stats.setConverted(receipts.stream().filter(r -> r.getConvertOrderNo() != null).count());
		stats.setConvertAmount(receipts.stream()
			.map(OutreachReceipt::getConvertAmount)
			.filter(a -> a != null)
			.reduce(BigDecimal.ZERO, BigDecimal::add));
		stats.setCost(receipts.stream()
			.map(OutreachReceipt::getCost)
			.filter(c -> c != null)
			.reduce(BigDecimal.ZERO, BigDecimal::add));
		return stats;
	}

	@Override
	public void reportReceipt(ReceiptReportCmd cmd) {
		OutreachReceipt receipt = outreachReceiptMapper.selectOne(Wrappers.<OutreachReceipt>lambdaQuery()
			.eq(OutreachReceipt::getTaskId, cmd.getTaskId())
			.eq(OutreachReceipt::getMemberId, cmd.getMemberId())
			.last("LIMIT 1"));
		OutreachReceipt update = new OutreachReceipt();
		if (receipt == null) {
			update.setTaskId(cmd.getTaskId());
			update.setMemberId(cmd.getMemberId());
			update.setSendStatus(cmd.getSendStatus());
			update.setSendTime(LocalDateTime.now());
			if (cmd.getSendStatus() != null && cmd.getSendStatus() == CrmConstants.RECEIPT_SENT) {
				update.setArriveTime(LocalDateTime.now());
			}
			update.setFailReason(cmd.getFailReason());
			update.setCost(cmd.getCost());
			update.setConvertOrderNo(cmd.getConvertOrderNo());
			update.setConvertAmount(cmd.getConvertAmount());
			outreachReceiptMapper.insert(update);
			return;
		}
		OutreachReceipt patch = new OutreachReceipt();
		patch.setId(receipt.getId());
		patch.setSendStatus(cmd.getSendStatus());
		if (receipt.getSendTime() == null) {
			patch.setSendTime(LocalDateTime.now());
		}
		if (cmd.getSendStatus() != null && cmd.getSendStatus() == CrmConstants.RECEIPT_SENT
				&& receipt.getArriveTime() == null) {
			patch.setArriveTime(LocalDateTime.now());
		}
		patch.setFailReason(cmd.getFailReason());
		patch.setCost(cmd.getCost());
		patch.setConvertOrderNo(cmd.getConvertOrderNo());
		patch.setConvertAmount(cmd.getConvertAmount());
		outreachReceiptMapper.updateById(patch);
	}

	private List<Long> resolveCrowdMemberIds(String crowdType, Long tagId, String crowdJson) {
		if (crowdType != null && crowdType.equalsIgnoreCase("CUSTOM")) {
			return parseMemberIds(crowdJson);
		}
		if (tagId == null) {
			return List.of();
		}
		MemberTag latest = memberTagMapper.selectOne(Wrappers.<MemberTag>lambdaQuery()
			.eq(MemberTag::getTagId, tagId)
			.orderByDesc(MemberTag::getCalcDate)
			.last("LIMIT 1"));
		if (latest == null) {
			return List.of();
		}
		return memberTagMapper.selectList(Wrappers.<MemberTag>lambdaQuery()
				.eq(MemberTag::getTagId, tagId)
				.eq(MemberTag::getCalcDate, latest.getCalcDate()))
			.stream()
			.map(MemberTag::getMemberId)
			.distinct()
			.toList();
	}

	private List<Long> parseMemberIds(String crowdJson) {
		if (!StringUtils.hasText(crowdJson)) {
			return List.of();
		}
		try {
			Map<String, List<Long>> parsed = objectMapper.readValue(crowdJson, new TypeReference<>() {
			});
			return parsed.getOrDefault("memberIds", List.of());
		}
		catch (Exception ex) {
			throw new BizException(CrmErrors.MKT_001, "crowdJson 格式错误，应形如 {\"memberIds\":[1,2]}");
		}
	}

	private OutreachTask requireTask(Long taskId) {
		OutreachTask task = taskId == null ? null : outreachTaskMapper.selectById(taskId);
		if (task == null) {
			throw new BizException(CrmErrors.MKT_001, "触达任务不存在");
		}
		return task;
	}

	private TagVO toVO(Tag tag) {
		TagVO vo = new TagVO();
		vo.setId(tag.getId());
		vo.setTagCode(tag.getTagCode());
		vo.setTagName(tag.getTagName());
		vo.setTagType(tag.getTagType());
		vo.setCalcRuleJson(tag.getCalcRuleJson());
		vo.setRefreshFreq(tag.getRefreshFreq());
		vo.setSource(tag.getSource());
		vo.setStatus(tag.getStatus());
		vo.setCreateTime(tag.getCreateTime());
		return vo;
	}

	private OutreachTaskVO toVO(OutreachTask task) {
		OutreachTaskVO vo = new OutreachTaskVO();
		vo.setId(task.getId());
		vo.setTaskNo(task.getTaskNo());
		vo.setTaskName(task.getTaskName());
		vo.setCrowdType(task.getCrowdType());
		vo.setTagId(task.getTagId());
		vo.setMemberCount(task.getMemberCount());
		vo.setChannel(task.getChannel());
		vo.setCouponId(task.getCouponId());
		vo.setTemplateContent(task.getTemplateContent());
		vo.setPlanTime(task.getPlanTime());
		vo.setBudgetAmount(task.getBudgetAmount());
		vo.setStatus(task.getStatus());
		vo.setCreateTime(task.getCreateTime());
		return vo;
	}

}
