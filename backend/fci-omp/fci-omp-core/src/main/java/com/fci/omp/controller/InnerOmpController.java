package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.omp.api.dto.ChannelSellable;
import com.fci.omp.service.ChannelAllocService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * OMP 域内部只读接口，供其他模块经 Feign 查询渠道对外可售量。
 *
 * <p>未配置的「SKU+门店+渠道」返回 {@code data=null}，不以 4xx 中断跨域降级。</p>
 */
@RestController
@RequestMapping("/inner/omp")
@RequiredArgsConstructor
@Tag(name = "内部接口")
public class InnerOmpController {

    private final ChannelAllocService channelAllocService;

    @GetMapping("/sellable")
    @Operation(summary = "查询渠道对外可售量")
    public ApiResult<ChannelSellable> sellable(
            @Parameter(description = "SKU ID", example = "1001") @RequestParam("skuId") Long skuId,
            @Parameter(description = "门店ID", example = "1") @RequestParam("storeId") Long storeId,
            @Parameter(description = "渠道（POS/SELF_MP/MEITUAN/ELEME/DOUYIN）", example = "SELF_MP") @RequestParam("channel") String channel) {
        return ApiResult.ok(channelAllocService.findSellable(skuId, storeId, channel));
    }
}