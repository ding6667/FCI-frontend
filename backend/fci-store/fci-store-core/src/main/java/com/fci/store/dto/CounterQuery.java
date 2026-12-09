package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class CounterQuery extends BaseQuery {

    @Schema(description = "门店ID", defaultValue = "1", example = "1")
    private Long storeId;

    @Schema(description = "收银台编号", defaultValue = "A01", example = "A01")
    private String counterCode;

    @Schema(description = "状态：0-停用 1-可用 2-故障", defaultValue = "1", example = "1")
    private Integer status;
}