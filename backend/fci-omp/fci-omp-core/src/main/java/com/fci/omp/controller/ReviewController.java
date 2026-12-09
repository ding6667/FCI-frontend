package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.omp.dto.ReviewQuery;
import com.fci.omp.dto.ReviewReplyCmd;
import com.fci.omp.dto.ReviewSaveCmd;
import com.fci.omp.dto.ReviewVO;
import com.fci.omp.service.ReviewService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('omp:review')")
@Tag(name = "购买评价")
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping
    @Operation(summary = "分页查询购买评价")
    public ApiResult<PageResult<ReviewVO>> page(ReviewQuery query) {
        return ApiResult.ok(reviewService.page(query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询购买评价详情")
    public ApiResult<ReviewVO> get(
            @Parameter(description = "评价ID", example = "1") @PathVariable("id") Long id) {
        return ApiResult.ok(reviewService.get(id));
    }

    @PostMapping
    @Operation(summary = "提交购买评价")
    public ApiResult<Long> create(@Valid @RequestBody ReviewSaveCmd cmd) {
        return ApiResult.ok(reviewService.create(cmd));
    }

    @PostMapping("/{id}/reply")
    @Operation(summary = "门店回复评价")
    public ApiResult<Void> reply(
            @Parameter(description = "评价ID", example = "1") @PathVariable("id") Long id,
            @Valid @RequestBody ReviewReplyCmd cmd) {
        reviewService.reply(id, cmd);
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除购买评价")
    public ApiResult<Void> delete(
            @Parameter(description = "评价ID", example = "1") @PathVariable("id") Long id) {
        reviewService.delete(id);
        return ApiResult.ok();
    }
}