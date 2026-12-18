package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
public class DailySettlementQuery extends BaseQuery {

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "收银台ID", defaultValue = "0", example = "1")
    private Long counterId;

    @Schema(description = "营业日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate bizDate;

    @Schema(description = "状态", defaultValue = "0", example = "0")
    private Integer status;

    @Schema(description = "差异分级", defaultValue = "1", example = "1")
    private Integer diffLevel;
}