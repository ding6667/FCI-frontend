package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.store.dto.ReservationQuery;
import com.fci.store.dto.ReservationSaveCmd;
import com.fci.store.dto.ReservationVO;
import com.fci.store.dto.ReservationVerifyCmd;
import com.fci.store.service.ReservationService;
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
@RequestMapping("/reservations")
@RequiredArgsConstructor
@Tag(name = "店内预订")
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    @PreAuthorize("hasAuthority('store:reservation')")
    @Operation(summary = "创建店内预订")
    public ApiResult<Long> create(@Valid @RequestBody ReservationSaveCmd cmd) {
        return ApiResult.ok(reservationService.create(cmd));
    }

    @PutMapping("/{id}/verify")
    @PreAuthorize("hasAuthority('store:reservation')")
    @Operation(summary = "核销预订")
    public ApiResult<Void> verify(
            @Parameter(description = "预订ID", example = "1") @PathVariable Long id,
            @Valid @RequestBody ReservationVerifyCmd cmd) {
        reservationService.verify(id, cmd);
        return ApiResult.ok();
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('store:reservation')")
    @Operation(summary = "超时取消预订")
    public ApiResult<Void> cancel(
            @Parameter(description = "预订ID", example = "1") @PathVariable Long id) {
        reservationService.cancel(id);
        return ApiResult.ok();
    }

    @GetMapping
    @PreAuthorize("hasAuthority('store:reservation')")
    @Operation(summary = "分页查询预订")
    public ApiResult<PageResult<ReservationVO>> page(ReservationQuery query) {
        return ApiResult.ok(reservationService.page(query));
    }
}