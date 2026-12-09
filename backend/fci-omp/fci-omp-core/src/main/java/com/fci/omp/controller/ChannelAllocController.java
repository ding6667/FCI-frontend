package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.omp.dto.ChannelAllocQuery;
import com.fci.omp.dto.ChannelAllocSaveCmd;
import com.fci.omp.dto.ChannelAllocVO;
import com.fci.omp.service.ChannelAllocService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/channel-allocs")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('omp:alloc')")
@Tag(name = "渠道可售量分配")
public class ChannelAllocController {

    private final ChannelAllocService channelAllocService;

    @GetMapping
    @Operation(summary = "分页查询渠道可售量分配")
    public ApiResult<PageResult<ChannelAllocVO>> page(ChannelAllocQuery query) {
        return ApiResult.ok(channelAllocService.page(query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询渠道可售量分配详情")
    public ApiResult<ChannelAllocVO> get(
            @Parameter(description = "分配ID", example = "1") @PathVariable("id") Long id) {
        return ApiResult.ok(channelAllocService.get(id));
    }

    @PostMapping
    @Operation(summary = "新增渠道可售量分配")
    public ApiResult<Long> create(@Valid @RequestBody ChannelAllocSaveCmd cmd) {
        return ApiResult.ok(channelAllocService.create(cmd));
    }

    @PutMapping("/{id}")
    @Operation(summary = "变更渠道可售量分配")
    public ApiResult<Void> update(
            @Parameter(description = "分配ID", example = "1") @PathVariable("id") Long id,
            @Valid @RequestBody ChannelAllocSaveCmd cmd) {
        channelAllocService.update(id, cmd);
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除渠道可售量分配")
    public ApiResult<Void> delete(
            @Parameter(description = "分配ID", example = "1") @PathVariable("id") Long id) {
        channelAllocService.delete(id);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/sync")
    @Operation(summary = "记录渠道同步结果（失败时保守下发）")
    public ApiResult<Void> sync(
            @Parameter(description = "分配ID", example = "1") @PathVariable("id") Long id,
            @Parameter(description = "同步状态（0-待同步 1-已同步 2-同步失败）", example = "2") @RequestParam("syncStatus") Integer syncStatus,
            @Parameter(description = "失败原因", example = "平台接口超时") @RequestParam(value = "failReason", required = false) String failReason) {
        channelAllocService.sync(id, syncStatus, failReason);
        return ApiResult.ok();
    }
}