package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 门店档案分页查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class StoreQuery extends BaseQuery {

    @Schema(description = "关键字（门店编码或名称模糊匹配）", defaultValue = "GX001", example = "GX001")
    private String keyword;

    @Schema(description = "所属区域", defaultValue = "华南", example = "华南")
    private String region;

    @Schema(description = "状态（枚举：0-停业 1-营业 2-筹备中）", defaultValue = "1", example = "1")
    private Integer status;
}