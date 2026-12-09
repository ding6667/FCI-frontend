package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class CashierShiftVO {

    @Schema(description = "收银员排班明细ID", defaultValue = "1", example = "1")
    private Long id;

    @Schema(description = "收银员（员工ID）", defaultValue = "1", example = "1")
    private Long cashierEmpId;

    @Schema(description = "收银台ID", defaultValue = "1", example = "1")
    private Long counterId;

    @Schema(description = "班次日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate shiftDate;

    @Schema(description = "班次时段", defaultValue = "早班", example = "早班")
    private String shiftTime;

    @Schema(description = "实际上岗时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime shiftStart;

    @Schema(description = "实际离岗时间", defaultValue = "2026-12-08 18:00:00", example = "2026-12-08 18:00:00")
    private LocalDateTime shiftEnd;

    @Schema(description = "开班现金备用金", defaultValue = "0.00", example = "0.00")
    private BigDecimal startCash;

    @Schema(description = "备注", defaultValue = "无", example = "无")
    private String remark;
}