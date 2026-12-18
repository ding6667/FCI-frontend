package com.fci.fin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.fin.constant.FinConstants;
import com.fci.fin.dto.CostDtos.SkuCostCmd;
import com.fci.fin.dto.CostDtos.SkuCostQuery;
import com.fci.fin.dto.CostDtos.SkuCostVO;
import com.fci.fin.entity.SkuCost;
import com.fci.fin.mapper.SkuCostMapper;
import com.fci.fin.service.SkuCostService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * SKU 成本实现：写入前取上一版成本；涨幅超过阈值需走员工域审批（TODO）。
 */
@Service
@RequiredArgsConstructor
public class SkuCostServiceImpl implements SkuCostService {

	private final SkuCostMapper skuCostMapper;

	@Override
	public SkuCostVO recordCost(SkuCostCmd cmd) {
		SkuCost prev = findLatest(cmd.getSkuId(), cmd.getStoreId());
		SkuCost row = new SkuCost();
		row.setSkuId(cmd.getSkuId());
		row.setStoreId(cmd.getStoreId() == null ? 0L : cmd.getStoreId());
		row.setBatchId(cmd.getBatchId());
		row.setCostType(cmd.getCostType());
		row.setCostPrice(cmd.getCostPrice());
		row.setPrevCostPrice(prev == null ? null : prev.getCostPrice());
		row.setChangeReason(cmd.getChangeReason());
		row.setRefNo(cmd.getRefNo());
		row.setEffectiveDate(cmd.getEffectiveDate());
		boolean needApproval = prev != null && prev.getCostPrice() != null
				&& prev.getCostPrice().signum() > 0
				&& cmd.getCostPrice().subtract(prev.getCostPrice()).abs()
						.compareTo(prev.getCostPrice().multiply(FinConstants.COST_APPROVAL_RATIO)) > 0;
		if (needApproval) {
			// TODO(跨模块): 涨跌幅超 20%（BR-14）需提交 fci-employee 审批中心，返回 approvalId 后回填
			row.setApprovalId(null);
		}
		skuCostMapper.insert(row);
		return toVO(row);
	}

	@Override
	public PageResult<SkuCostVO> page(SkuCostQuery query) {
		Page<SkuCost> page = skuCostMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()),
				Wrappers.<SkuCost>lambdaQuery()
					.eq(query.getSkuId() != null, SkuCost::getSkuId, query.getSkuId())
					.eq(query.getStoreId() != null, SkuCost::getStoreId, query.getStoreId())
					.eq(query.getCostType() != null, SkuCost::getCostType, query.getCostType())
					.orderByDesc(SkuCost::getEffectiveDate)
					.orderByDesc(SkuCost::getId));
		List<SkuCostVO> records = page.getRecords().stream().map(this::toVO).toList();
		return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
	}

	@Override
	public SkuCostVO latestCost(Long skuId, Long storeId) {
		SkuCost latest = findLatest(skuId, storeId);
		if (latest == null) {
			throw new BizException(FinErrorsLocal.COST_NOT_FOUND, "该 SKU 尚无成本记录");
		}
		return toVO(latest);
	}

	private SkuCost findLatest(Long skuId, Long storeId) {
		return skuCostMapper.selectOne(Wrappers.<SkuCost>lambdaQuery()
			.eq(SkuCost::getSkuId, skuId)
			.eq(storeId != null && storeId > 0, SkuCost::getStoreId, storeId)
			.orderByDesc(SkuCost::getEffectiveDate)
			.orderByDesc(SkuCost::getId)
			.last("LIMIT 1"));
	}

	private SkuCostVO toVO(SkuCost row) {
		SkuCostVO vo = new SkuCostVO();
		vo.setId(row.getId());
		vo.setSkuId(row.getSkuId());
		vo.setStoreId(row.getStoreId());
		vo.setBatchId(row.getBatchId());
		vo.setCostType(row.getCostType());
		vo.setCostPrice(row.getCostPrice());
		vo.setPrevCostPrice(row.getPrevCostPrice());
		vo.setChangeReason(row.getChangeReason());
		vo.setRefNo(row.getRefNo());
		vo.setEffectiveDate(row.getEffectiveDate());
		vo.setApprovalId(row.getApprovalId());
		vo.setCreateTime(row.getCreateTime());
		return vo;
	}

	/** 成本域错误码，错误码字典未单列，按 FIN 本地约定。 */
	static final class FinErrorsLocal {

		static final String COST_NOT_FOUND = "FIN_COST_001";

		private FinErrorsLocal() {
		}

	}

}
