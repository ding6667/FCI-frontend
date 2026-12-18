package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.store.dto.StoreQuery;
import com.fci.store.dto.StoreSaveCmd;
import com.fci.store.dto.StoreVO;
import com.fci.store.service.StoreAdminService;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/stores")
@Tag(name = "门店档案")
public class StoreAdminController {

    private final StoreAdminService storeAdminService;

    @PostMapping
    @PreAuthorize("hasAuthority('store:store')")
    @Operation(summary = "新增门店")
    public ApiResult<Long> create(@Valid @RequestBody StoreSaveCmd cmd) {
        return ApiResult.ok(storeAdminService.create(cmd));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('store:store')")
    @Operation(summary = "变更门店")
    public ApiResult<Void> update(
            @Parameter(description = "门店ID", example = "1") @PathVariable Long id,
            @Valid @RequestBody StoreSaveCmd cmd) {
        storeAdminService.update(id, cmd);
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('store:store')")
    @Operation(summary = "软删除门店")
    public ApiResult<Void> delete(
            @Parameter(description = "门店ID", example = "1") @PathVariable Long id) {
        storeAdminService.delete(id);
        return ApiResult.ok();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('store:store')")
    @Operation(summary = "查询门店详情")
    public ApiResult<StoreVO> detail(
            @Parameter(description = "门店ID", example = "1") @PathVariable Long id) {
        return ApiResult.ok(storeAdminService.detail(id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('store:store')")
    @Operation(summary = "分页查询门店")
    public ApiResult<PageResult<StoreVO>> page(StoreQuery query) {
        return ApiResult.ok(storeAdminService.page(query));
    }
}