package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.store.dto.DailySettlementVO;
import com.fci.store.dto.DiffHandleCmd;
import com.fci.store.dto.ManualReweighCmd;
import com.fci.store.dto.WeighCmd;
import com.fci.store.dto.WeighingVO;
import com.fci.store.service.SettlementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequiredArgsConstructor
@Tag(name = "称重与日结")
public class SettlementController {

    private final SettlementService settlementService;

    @PostMapping("/weighings")
    @PreAuthorize("hasAuthority('store:weighing')")
    @Operation(summary = "称重计价并留证")
    public ApiResult<WeighingVO> recordWeighing(@Valid @RequestBody WeighCmd cmd) {
        return ApiResult.ok(settlementService.recordWeighing(cmd));
    }

    @PostMapping("/weighings/{weighId}:manual-reweigh")
    @PreAuthorize("hasAuthority('store:weighing')")
    @Operation(summary = "手工改重（争议复秤，只追加）")
    public ApiResult<BigDecimal> manualReweigh(
            @Parameter(description = "原称重记录ID", example = "1") @PathVariable Long weighId,
            @Valid @RequestBody ManualReweighCmd cmd) {
        return ApiResult.ok(settlementService.manualReweigh(weighId, cmd.getNetWeight(), cmd.getApprovalId()));
    }

    @PostMapping("/settlements:daily")
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "日结与长短款分级（同键覆盖）")
    public ApiResult<DailySettlementVO> dailySettle(
            @Parameter(description = "门店ID", example = "1") @RequestParam("storeId") Long storeId,
            @Parameter(description = "营业日期", example = "2026-12-08")
            @RequestParam("bizDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bizDate) {
        return ApiResult.ok(settlementService.dailySettle(storeId, bizDate));
    }

    @PostMapping("/settlements/{id}:handle-diff")
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "长短款差异处置")
    public ApiResult<Void> handleDiff(
            @Parameter(description = "日结单ID", example = "1") @PathVariable("id") Long id,
            @Valid @RequestBody DiffHandleCmd cmd) {
        settlementService.handleDiff(id, cmd.getReason(), cmd.getApproverEmpId());
        return ApiResult.ok();
    }

    @GetMapping("/settlements:offline-allowed")
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "离线收银准入判定")
    public ApiResult<Boolean> offlineSettleAllowed(
            @Parameter(description = "门店ID", example = "1") @RequestParam("storeId") Long storeId) {
        return ApiResult.ok(settlementService.offlineSettleAllowed(storeId));
    }
}