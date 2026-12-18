package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.store.dto.HandoverConfirmCmd;
import com.fci.store.dto.ShiftHandoverQuery;
import com.fci.store.dto.ShiftHandoverSaveCmd;
import com.fci.store.dto.ShiftHandoverVO;
import com.fci.store.service.ShiftHandoverService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "交接班")
public class ShiftHandoverController {

    private final ShiftHandoverService shiftHandoverService;

    @PostMapping("/shift-handovers")
    @PreAuthorize("hasAuthority('store:handover')")
    @Operation(summary = "登记交接班")
    public ApiResult<Long> create(@RequestBody ShiftHandoverSaveCmd cmd) {
        return ApiResult.ok(shiftHandoverService.create(cmd));
    }

    @PutMapping("/shift-handovers/{id}/confirm")
    @PreAuthorize("hasAuthority('store:handover')")
    @Operation(summary = "确认交接班")
    public ApiResult<Void> confirm(@PathVariable Long id, @RequestBody HandoverConfirmCmd cmd) {
        cmd.setId(id);
        shiftHandoverService.confirm(cmd);
        return ApiResult.ok();
    }

    @GetMapping("/shift-handovers/{id}")
    @PreAuthorize("hasAuthority('store:handover')")
    @Operation(summary = "查询交接班")
    public ApiResult<ShiftHandoverVO> findById(@PathVariable Long id) {
        return ApiResult.ok(shiftHandoverService.findById(id));
    }

    @GetMapping("/shift-handovers")
    @PreAuthorize("hasAuthority('store:handover')")
    @Operation(summary = "分页查询交接班")
    public ApiResult<PageResult<ShiftHandoverVO>> page(ShiftHandoverQuery query) {
        return ApiResult.ok(shiftHandoverService.page(query));
    }
}