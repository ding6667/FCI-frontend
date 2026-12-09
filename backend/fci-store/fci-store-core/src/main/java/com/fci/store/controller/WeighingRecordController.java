package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.store.dto.WeighingQuery;
import com.fci.store.dto.WeighingSaveCmd;
import com.fci.store.dto.WeighingVO;
import com.fci.store.service.WeighingRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/weighing-records")
@RequiredArgsConstructor
@Tag(name = "称重计价")
public class WeighingRecordController {

    private final WeighingRecordService weighingRecordService;

    @PostMapping
    @PreAuthorize("hasAuthority('store:weighing')")
    @Operation(summary = "新增称重记录")
    public ApiResult<Long> create(@Valid @RequestBody WeighingSaveCmd cmd) {
        return ApiResult.ok(weighingRecordService.save(cmd));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('store:weighing')")
    @Operation(summary = "分页查询称重记录")
    public ApiResult<PageResult<WeighingVO>> page(WeighingQuery query) {
        return ApiResult.ok(weighingRecordService.page(query));
    }
}