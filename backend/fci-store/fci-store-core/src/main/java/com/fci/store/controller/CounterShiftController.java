package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.store.dto.CashierShiftSaveCmd;
import com.fci.store.dto.CashierShiftVO;
import com.fci.store.dto.CounterShiftQuery;
import com.fci.store.dto.CounterShiftSaveCmd;
import com.fci.store.dto.CounterShiftVO;
import com.fci.store.service.CounterShiftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "收银班次")
public class CounterShiftController {

    private final CounterShiftService counterShiftService;

    @PostMapping("/counter-shifts")
    @PreAuthorize("hasAuthority('store:counter-shift')")
    @Operation(summary = "新增收银班次")
    public ApiResult<Long> createShift(@RequestBody CounterShiftSaveCmd cmd) {
        return ApiResult.ok(counterShiftService.createShift(cmd));
    }

    @PutMapping("/counter-shifts/{id}")
    @PreAuthorize("hasAuthority('store:counter-shift')")
    @Operation(summary = "修改收银班次")
    public ApiResult<Void> changeShift(@PathVariable Long id, @RequestBody CounterShiftSaveCmd cmd) {
        counterShiftService.changeShift(id, cmd);
        return ApiResult.ok();
    }

    @GetMapping("/counter-shifts")
    @PreAuthorize("hasAuthority('store:counter-shift')")
    @Operation(summary = "分页查询收银班次")
    public ApiResult<PageResult<CounterShiftVO>> page(CounterShiftQuery query) {
        return ApiResult.ok(counterShiftService.page(query));
    }

    @PostMapping("/cashier-shifts")
    @PreAuthorize("hasAuthority('store:cashier-shift')")
    @Operation(summary = "收银员开班")
    public ApiResult<Long> open(@RequestBody CashierShiftSaveCmd cmd) {
        return ApiResult.ok(counterShiftService.openCashierShift(cmd));
    }

    @PutMapping("/cashier-shifts/{id}/close")
    @PreAuthorize("hasAuthority('store:cashier-shift')")
    @Operation(summary = "收银员离岗")
    public ApiResult<Void> close(@PathVariable Long id,
                                 @RequestBody(required = false) CashierShiftSaveCmd cmd) {
        counterShiftService.closeCashierShift(id, cmd);
        return ApiResult.ok();
    }

    @GetMapping("/cashier-shifts")
    @PreAuthorize("hasAuthority('store:cashier-shift')")
    @Operation(summary = "分页查询收银员排班明细")
    public ApiResult<PageResult<CashierShiftVO>> cashierPage(CounterShiftQuery query) {
        return ApiResult.ok(counterShiftService.cashierPage(query));
    }
}