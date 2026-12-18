package com.fci.fin.api;

import com.fci.common.api.ApiResult;
import com.fci.fin.dto.BiDtos.BatchWasteUpsertCmd;
import com.fci.fin.dto.BiDtos.DailySalesUpsertCmd;
import com.fci.fin.dto.CostDtos.SkuCostVO;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.fin.dto.ReconDtos.CreditUsedVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * FIN 对外预留契约（cloud 形态），订单/结算/库存等域按此声明客户端即可调用。
 *
 * <p>本服务不启用 {@code @EnableFeignClients}，该接口仅作为契约声明；服务端实现在
 * {@code InnerFinController}，路径一一对应。</p>
 *
 * @author 韩德沛 2400580417
 */
@FeignClient(contextId = "remoteFinService", name = "fci-fin", path = "/inner/fin")
public interface RemoteFinService {

	/** 按支付流水号查询支付结果（订单域推进状态前核账）。 */
	@GetMapping("/payments/{payNo}")
	ApiResult<PaymentVO> getPayment(@PathVariable("payNo") String payNo);

	/** SKU 最新成本（订单域算毛利、定价参考）。 */
	@GetMapping("/sku-costs/latest")
	ApiResult<SkuCostVO> latestCost(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId);

	/** 渠道挂账额度（渠道同步域限制发货联动，BR-26）。 */
	@GetMapping("/reconciliations/credit-used")
	ApiResult<CreditUsedVO> creditUsed(@RequestParam("channel") String channel);

	/** ETL 推送日销售宽表。 */
	@PostMapping("/reports/daily-sales")
	ApiResult<Void> upsertDailySales(@RequestBody DailySalesUpsertCmd cmd);

	/** ETL 推送批次损耗宽表。 */
	@PostMapping("/reports/batch-waste")
	ApiResult<Void> upsertBatchWaste(@RequestBody BatchWasteUpsertCmd cmd);

}
