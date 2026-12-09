package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.store.dto.EmployeeVO;
import com.fci.store.dto.HandoverCmd;
import com.fci.store.dto.ShiftChangeCmd;
import com.fci.store.dto.ShiftScheduleCmd;
import com.fci.store.service.ShiftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 排班与交接动作端点（C-AUTH-DESIGN@1，与既有管理端 CRUD 并存）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "排班与交接")
public class ShiftController {

    private final ShiftService shiftService;

    @PostMapping("/shifts:schedule")
    @PreAuthorize("hasAuthority('store:counter-shift')")
    @Operation(summary = "排班")
    public ApiResult<String> schedule(@RequestBody ShiftScheduleCmd cmd) {
        return ApiResult.ok(shiftService.schedule(cmd));
    }

    @PostMapping("/shifts:handover")
    @PreAuthorize("hasAuthority('store:handover')")
    @Operation(summary = "交接班登记")
    public ApiResult<Void> handover(@RequestBody HandoverCmd cmd) {
        shiftService.handover(cmd);
        return ApiResult.ok();
    }

    @GetMapping("/shifts:current-cashier")
    @PreAuthorize("hasAuthority('store:cashier-shift')")
    @Operation(summary = "查询当班收银员")
    public ApiResult<EmployeeVO> currentCashier(
            @Parameter(description = "收银台ID", example = "1") @RequestParam("counterId") Long counterId,
            @Parameter(description = "班次日期 yyyy-MM-dd", example = "2026-12-08")
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Parameter(description = "班次时段", example = "早班") @RequestParam("slot") String slot) {
        return ApiResult.ok(shiftService.currentCashier(counterId, date, slot));
    }

    @PostMapping("/shifts/{shiftId}:change")
    @PreAuthorize("hasAuthority('store:counter-shift')")
    @Operation(summary = "换班")
    public ApiResult<Void> changeShift(
            @Parameter(description = "班次ID", example = "1") @PathVariable("shiftId") Long shiftId,
            @RequestBody ShiftChangeCmd cmd) {
        shiftService.changeShift(shiftId, cmd.getNewEmpId(), cmd.getReason(), cmd.getApprovalId());
        return ApiResult.ok();
    }
}