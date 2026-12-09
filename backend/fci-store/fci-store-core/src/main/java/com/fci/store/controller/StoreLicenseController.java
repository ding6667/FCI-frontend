package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.store.dto.LicenseExpiryVO;
import com.fci.store.dto.StoreLicenseSaveCmd;
import com.fci.store.dto.StoreLicenseVO;
import com.fci.store.service.StoreLicenseService;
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

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/store-licenses")
@Tag(name = "门店证照")
public class StoreLicenseController {

    private final StoreLicenseService storeLicenseService;

    @PostMapping
    @PreAuthorize("hasAuthority('store:license')")
    @Operation(summary = "新增证照")
    public ApiResult<Long> create(@Valid @RequestBody StoreLicenseSaveCmd cmd) {
        return ApiResult.ok(storeLicenseService.create(cmd));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('store:license')")
    @Operation(summary = "变更证照")
    public ApiResult<Void> update(
            @Parameter(description = "证照ID", example = "1") @PathVariable Long id,
            @Valid @RequestBody StoreLicenseSaveCmd cmd) {
        storeLicenseService.update(id, cmd);
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('store:license')")
    @Operation(summary = "软删除证照")
    public ApiResult<Void> delete(
            @Parameter(description = "证照ID", example = "1") @PathVariable Long id) {
        storeLicenseService.delete(id);
        return ApiResult.ok();
    }

    @GetMapping
    @PreAuthorize("hasAuthority('store:license')")
    @Operation(summary = "按门店查询证照清单（含到期预警）")
    public ApiResult<List<StoreLicenseVO>> listByStore(
            @Parameter(description = "门店ID", example = "1", required = true) @RequestParam("storeId") Long storeId) {
        return ApiResult.ok(storeLicenseService.listByStore(storeId));
    }

    @GetMapping("/expiry-warnings")
    @PreAuthorize("hasAuthority('store:license')")
    @Operation(summary = "查询证照到期预警清单")
    public ApiResult<List<LicenseExpiryVO>> expiryWarnings(
            @Parameter(description = "预警天数阈值，缺省按每条证照的预警天数", example = "60")
            @RequestParam(value = "warnDays", required = false) Integer warnDays) {
        return ApiResult.ok(storeLicenseService.expiryWarnings(warnDays));
    }
}