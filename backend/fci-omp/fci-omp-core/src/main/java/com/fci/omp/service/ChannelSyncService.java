package com.fci.omp.service;

import java.math.BigDecimal;

public interface ChannelSyncService {

    /**
     * 重算并下发某「SKU+门店」下所有渠道的可售量。
     */
    void publishSellable(Long skuId, Long storeId);

    /**
     * 锁定某渠道的已售量。
     */
    void onChannelLock(String channel, Long skuId, BigDecimal qty);

    /**
     * 重试同步失败的记录，返回本次恢复成功的条数。
     */
    int retryFailedSync();
}