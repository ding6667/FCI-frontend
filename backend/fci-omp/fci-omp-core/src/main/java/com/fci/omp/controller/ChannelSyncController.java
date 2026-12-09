package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.omp.dto.ChannelLockCmd;
import com.fci.omp.dto.ChannelPublishCmd;
import com.fci.omp.service.ChannelSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/channels")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('omp:channel')")
@Tag(name = "渠道同步")
public class ChannelSyncController {

    private final ChannelSyncService channelSyncService;

    @PostMapping("/publish")
    @Operation(summary = "重算并下发渠道可售量", description = "重算指定 SKU 与门店下所有渠道的可售量并下发")
    public ApiResult<Void> publish(@Valid @RequestBody ChannelPublishCmd cmd) {
        channelSyncService.publishSellable(cmd.getSkuId(), cmd.getStoreId());
        return ApiResult.ok();
    }

    @PostMapping("/locks")
    @Operation(summary = "锁定渠道可售量", description = "对指定渠道的已售量进行锁定，锁定数量不得超过分配量")
    public ApiResult<Void> lock(@Valid @RequestBody ChannelLockCmd cmd) {
        channelSyncService.onChannelLock(cmd.getChannel(), cmd.getSkuId(), cmd.getQty());
        return ApiResult.ok();
    }

    @PostMapping("/retry-failed")
    @Operation(summary = "重试同步失败的渠道记录", description = "重试所有同步状态为失败的渠道记录并返回成功条数")
    public ApiResult<Integer> retryFailed() {
        return ApiResult.ok(channelSyncService.retryFailedSync());
    }
}