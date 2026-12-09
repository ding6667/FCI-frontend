package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 配送区域分页查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DeliveryAreaQuery extends BaseQuery {

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "区域编码", defaultValue = "AREA001", example = "AREA001")
    private String areaCode;

    @Schema(description = "状态（枚举：0-关闭 1-开放）", defaultValue = "1", example = "1")
    private Integer status;
}