package com.fci.crm.remote;

import com.fci.common.api.ApiResult;
import com.fci.crm.remote.dto.MemberOrderStatDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 【TODO-跨模块】CRM 依赖订单域，但 fci-order 尚未在本仓库落地。
 *
 * <p>本接口只声明 CRM 所需的最小接口集，订单域上线后由其提供 /inner/order 实现；
 * 在此之前相关功能以 TODO 占位（会员注销前未完成订单校验、RFM 标签计算）。</p>
 *
 * @author 韩德沛 2400580417
 */
@FeignClient(contextId = "remoteOrderService", name = "fci-order", path = "/inner/order")
public interface RemoteOrderService {

	/**
	 * TODO(订单域): 统计会员未完成订单数（待支付/待出库/配送中），用于注销前校验。
	 */
	@GetMapping("/members/{memberId}/unfinished-count")
	ApiResult<Long> countUnfinishedOrders(@RequestParam("memberId") Long memberId);

	/**
	 * TODO(订单域): 会员近 90 天消费统计，用于 RFM 标签计算（R 最近消费天数 / F 频次 / M 金额）。
	 */
	@GetMapping("/members/{memberId}/stat")
	ApiResult<MemberOrderStatDTO> memberOrderStat(@RequestParam("memberId") Long memberId);

}
