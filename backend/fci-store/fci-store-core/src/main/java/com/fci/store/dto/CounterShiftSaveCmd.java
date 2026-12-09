package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CounterShiftSaveCmd {

    @Schema(description = "收银台ID", defaultValue = "1", example = "1")
    private Long counterId;

    @Schema(description = "门店ID", defaultValue = "1", example = "1")
    private Long storeId;

    @Schema(description = "班次日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate shiftDate;

    @Schema(description = "班次时段：早班 中班 晚班", defaultValue = "早班", example = "早班")
    private String shiftTime;

    @Schema(description = "本班次唯一负责人（员工ID）", defaultValue = "1", example = "1")
    private Long cashierEmpId;

    @Schema(description = "排班人（员工ID）", defaultValue = "1", example = "1")
    private Long scheduledBy;
}