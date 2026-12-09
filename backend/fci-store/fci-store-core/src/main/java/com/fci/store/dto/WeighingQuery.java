package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class WeighingQuery extends BaseQuery {

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "SKU ID", defaultValue = "0", example = "1")
    private Long skuId;

    @Schema(description = "关联订单ID", defaultValue = "0", example = "1")
    private Long orderId;

    @Schema(description = "称重来源", defaultValue = "1", example = "1")
    private Integer weighSource;
}