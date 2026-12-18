package com.fci.omp.api.dto;

import java.math.BigDecimal;

/**
 * 渠道可售量快照，供其他模块经 Feign 读取 OMP 对外可售量。
 *
 * @param skuId            本地 SKU ID
 * @param storeId          本地门店 ID
 * @param channel          渠道
 * @param sellableQty      对外可售量（分配量 - 已锁量）
 * @param conservativeFlag 是否按保守值下发：0-否 1-是
 */
public record ChannelSellable(Long skuId, Long storeId, String channel, BigDecimal sellableQty,
		Integer conservativeFlag) {
}