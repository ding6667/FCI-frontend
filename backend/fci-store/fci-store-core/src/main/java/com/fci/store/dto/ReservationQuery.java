package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ReservationQuery extends BaseQuery {

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "会员ID", defaultValue = "0", example = "1")
    private Long memberId;

    @Schema(description = "状态", defaultValue = "0", example = "2")
    private Integer status;
}