package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 渠道锁定入参。
 */
@Data
public class ChannelLockCmd {

    @NotNull
    @Schema(description = "渠道", defaultValue = "SELF_MP", example = "SELF_MP")
    private String channel;

    @NotNull
    @Schema(description = "SKU ID", defaultValue = "1001", example = "1001")
    private Long skuId;

    @NotNull
    @Schema(description = "锁定数量", defaultValue = "1.000", example = "1.000")
    private BigDecimal qty;
}