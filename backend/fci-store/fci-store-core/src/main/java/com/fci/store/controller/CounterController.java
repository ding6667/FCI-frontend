package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.store.dto.CounterQuery;
import com.fci.store.dto.CounterSaveCmd;
import com.fci.store.dto.CounterVO;
import com.fci.store.service.CounterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@RestController
@RequiredArgsConstructor
@RequestMapping("/counters")
@Tag(name = "收银台")
public class CounterController {

    private final CounterService counterService;

    @PostMapping
    @PreAuthorize("hasAuthority('store:counter')")
    @Operation(summary = "新增收银台")
    public ApiResult<Long> create(@RequestBody CounterSaveCmd cmd) {
        return ApiResult.ok(counterService.create(cmd));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('store:counter')")
    @Operation(summary = "修改收银台")
    public ApiResult<Void> update(@PathVariable Long id, @RequestBody CounterSaveCmd cmd) {
        counterService.update(id, cmd);
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('store:counter')")
    @Operation(summary = "删除收银台")
    public ApiResult<Void> delete(@PathVariable Long id) {
        counterService.delete(id);
        return ApiResult.ok();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('store:counter')")
    @Operation(summary = "查询收银台")
    public ApiResult<CounterVO> findById(@PathVariable Long id) {
        return ApiResult.ok(counterService.findById(id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('store:counter')")
    @Operation(summary = "分页查询收银台")
    public ApiResult<PageResult<CounterVO>> page(CounterQuery query) {
        return ApiResult.ok(counterService.page(query));
    }
}