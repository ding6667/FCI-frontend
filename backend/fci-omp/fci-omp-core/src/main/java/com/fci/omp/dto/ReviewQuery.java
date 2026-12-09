package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 购买评价分页查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ReviewQuery extends BaseQuery {

    @Schema(description = "SKU ID", defaultValue = "0", example = "1001")
    private Long skuId;

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "会员ID", defaultValue = "0", example = "2001")
    private Long memberId;

    @Schema(description = "订单ID", defaultValue = "0", example = "100001")
    private Long orderId;

    @Schema(description = "是否展示（1-展示 0-隐藏）", defaultValue = "1", example = "1")
    private Integer visibleFlag;
}