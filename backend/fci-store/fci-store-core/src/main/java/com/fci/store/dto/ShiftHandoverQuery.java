package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
public class ShiftHandoverQuery extends BaseQuery {

    @Schema(description = "门店ID", defaultValue = "1", example = "1")
    private Long storeId;

    @Schema(description = "收银台ID", defaultValue = "1", example = "1")
    private Long counterId;

    @Schema(description = "班次日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate shiftDate;

    @Schema(description = "状态：0-待交接 1-已交接 2-差异待核", defaultValue = "0", example = "0")
    private Integer status;
}