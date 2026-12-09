package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 渠道可售量分配分页查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ChannelAllocQuery extends BaseQuery {

    @Schema(description = "SKU ID", defaultValue = "0", example = "1001")
    private Long skuId;

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "渠道（POS/SELF_MP/MEITUAN/ELEME/DOUYIN）", defaultValue = "SELF_MP", example = "SELF_MP")
    private String channel;

    @Schema(description = "同步状态（枚举：0-待同步 1-已同步 2-同步失败）", defaultValue = "0", example = "0")
    private Integer syncStatus;
}