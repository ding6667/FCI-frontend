package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.store.dto.FoodSafetyLedgerQuery;
import com.fci.store.dto.FoodSafetyLedgerSaveCmd;
import com.fci.store.dto.FoodSafetyLedgerVO;
import com.fci.store.service.FoodSafetyLedgerService;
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
@RequiredArgsConstructor
@RequestMapping("/food-safety-ledgers")
@Tag(name = "食安台账")
public class FoodSafetyLedgerController {

    private final FoodSafetyLedgerService foodSafetyLedgerService;

    @PostMapping
    @PreAuthorize("hasAuthority('store:food-safety')")
    @Operation(summary = "录入食安台账")
    public ApiResult<Long> create(@Valid @RequestBody FoodSafetyLedgerSaveCmd cmd) {
        return ApiResult.ok(foodSafetyLedgerService.create(cmd));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('store:food-safety')")
    @Operation(summary = "分页查询食安台账")
    public ApiResult<PageResult<FoodSafetyLedgerVO>> page(FoodSafetyLedgerQuery query) {
        return ApiResult.ok(foodSafetyLedgerService.page(query));
    }
}