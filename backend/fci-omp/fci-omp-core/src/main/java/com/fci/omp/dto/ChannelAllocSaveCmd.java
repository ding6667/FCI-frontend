package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 渠道可售量分配保存入参。
 */
@Data
public class ChannelAllocSaveCmd {

    @NotNull
    @Schema(description = "SKU ID", defaultValue = "0", example = "1001")
    private Long skuId;

    @NotNull
    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @NotNull
    @Schema(description = "渠道（POS/SELF_MP/MEITUAN/ELEME/DOUYIN）", defaultValue = "SELF_MP", example = "SELF_MP")
    private String channel;

    @NotNull
    @Schema(description = "线上分配比例（0~1）", defaultValue = "0.5000", example = "0.5000")
    private BigDecimal allocRatio;

    @Schema(description = "可用量快照", defaultValue = "0.000", example = "100.000")
    private BigDecimal totalAvailable;

    @Schema(description = "分配给本渠道的量", defaultValue = "0.000", example = "50.000")
    private BigDecimal allocQty;

    @Schema(description = "本渠道已锁量", defaultValue = "0.000", example = "10.000")
    private BigDecimal lockedQty;

    @Schema(description = "是否按保守值下发（1-是 0-否）", defaultValue = "0", example = "0")
    private Integer conservativeFlag;

    @Schema(description = "同步状态（枚举：0-待同步 1-已同步 2-同步失败）", defaultValue = "0", example = "0")
    private Integer syncStatus;

    @Schema(description = "失败原因，失败期间保守下发", defaultValue = "", example = "平台接口超时")
    private String failReason;
}