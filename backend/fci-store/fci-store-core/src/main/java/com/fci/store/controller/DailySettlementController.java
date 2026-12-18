package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.store.dto.DailySettlementQuery;
import com.fci.store.dto.DailySettlementSaveCmd;
import com.fci.store.dto.DailySettlementVO;
import com.fci.store.dto.SettlementReviewCmd;
import com.fci.store.service.DailySettlementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/daily-settlements")
@RequiredArgsConstructor
@Tag(name = "日结核对")
public class DailySettlementController {

    private final DailySettlementService dailySettlementService;

    @PostMapping
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "提交日结单")
    public ApiResult<Long> create(@Valid @RequestBody DailySettlementSaveCmd cmd) {
        return ApiResult.ok(dailySettlementService.submit(cmd));
    }

    @PutMapping("/{id}/review")
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "复核日结单")
    public ApiResult<Void> review(
            @Parameter(description = "日结单ID", example = "1") @PathVariable Long id,
            @Valid @RequestBody SettlementReviewCmd cmd) {
        dailySettlementService.review(id, cmd);
        return ApiResult.ok();
    }

    @GetMapping
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "分页查询日结单")
    public ApiResult<PageResult<DailySettlementVO>> page(DailySettlementQuery query) {
        return ApiResult.ok(dailySettlementService.page(query));
    }
}