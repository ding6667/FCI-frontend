package com.fci.fin.service;

import com.fci.common.api.PageResult;
import com.fci.fin.dto.CostDtos.SkuCostCmd;
import com.fci.fin.dto.CostDtos.SkuCostQuery;
import com.fci.fin.dto.CostDtos.SkuCostVO;

/**
 * SKU 成本服务（BR-05/BR-14，涨幅超阈值需审批 TODO 员工域）。
 */
public interface SkuCostService {

	SkuCostVO recordCost(SkuCostCmd cmd);

	PageResult<SkuCostVO> page(SkuCostQuery query);

	SkuCostVO latestCost(Long skuId, Long storeId);

}
