package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 门店状态变更入参。
 */
public record StoreStatusCmd(
        @Schema(description = "门店ID", defaultValue = "1", example = "1") Long storeId,
        @Schema(description = "门店状态（0-停业 1-营业 2-筹备中）", defaultValue = "1", example = "1") Integer status,
        @Schema(description = "变更原因", defaultValue = "", example = "") String reason,
        @Schema(description = "操作人ID", defaultValue = "0", example = "1") Long operatorEmpId) {
}