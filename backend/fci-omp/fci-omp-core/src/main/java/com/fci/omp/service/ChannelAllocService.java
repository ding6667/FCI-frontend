package com.fci.omp.service;

import com.fci.common.api.PageResult;
import com.fci.omp.api.dto.ChannelSellable;
import com.fci.omp.dto.ChannelAllocQuery;
import com.fci.omp.dto.ChannelAllocSaveCmd;
import com.fci.omp.dto.ChannelAllocVO;

public interface ChannelAllocService {

    PageResult<ChannelAllocVO> page(ChannelAllocQuery query);

    ChannelAllocVO get(Long id);

    Long create(ChannelAllocSaveCmd cmd);

    void update(Long id, ChannelAllocSaveCmd cmd);

    void delete(Long id);

    /**
     * 记录一次渠道同步结果：失败时置 conservativeFlag=1 并保留失败原因，成功时恢复。
     */
    void sync(Long id, Integer syncStatus, String failReason);

    /**
     * 查询某「SKU+门店+渠道」的对外可售量，未配置返回 {@code null}。
     */
    ChannelSellable findSellable(Long skuId, Long storeId, String channel);
}