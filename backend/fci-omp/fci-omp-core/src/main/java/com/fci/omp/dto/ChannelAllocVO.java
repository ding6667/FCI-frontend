package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 渠道可售量分配展示对象。
 */
@Data
public class ChannelAllocVO {

    @Schema(description = "主键ID", defaultValue = "0", example = "1")
    private Long id;

    @Schema(description = "SKU ID", defaultValue = "0", example = "1001")
    private Long skuId;

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "渠道（POS/SELF_MP/MEITUAN/ELEME/DOUYIN）", defaultValue = "SELF_MP", example = "SELF_MP")
    private String channel;

    @Schema(description = "线上分配比例（0~1）", defaultValue = "0.5000", example = "0.5000")
    private BigDecimal allocRatio;

    @Schema(description = "可用量快照", defaultValue = "0.000", example = "100.000")
    private BigDecimal totalAvailable;

    @Schema(description = "分配给本渠道的量", defaultValue = "0.000", example = "50.000")
    private BigDecimal allocQty;

    @Schema(description = "本渠道已锁量", defaultValue = "0.000", example = "10.000")
    private BigDecimal lockedQty;

    @Schema(description = "对外可售量（分配-已锁）", defaultValue = "0.000", example = "40.000")
    private BigDecimal sellableQty;

    @Schema(description = "是否按保守值下发（1-是 0-否）", defaultValue = "0", example = "0")
    private Integer conservativeFlag;

    @Schema(description = "同步状态（枚举：0-待同步 1-已同步 2-同步失败）", defaultValue = "0", example = "0")
    private Integer syncStatus;

    @Schema(description = "最近同步时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime syncTime;

    @Schema(description = "失败原因，失败期间保守下发", defaultValue = "", example = "平台接口超时")
    private String failReason;

    @Schema(description = "创建时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime createTime;

    @Schema(description = "更新时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime updateTime;
}