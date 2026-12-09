package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class HandoverCmd {

    @Schema(description = "门店ID", defaultValue = "1", example = "1")
    private Long storeId;

    @Schema(description = "收银台ID", defaultValue = "1", example = "1")
    private Long counterId;

    @Schema(description = "班次日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate shiftDate;

    @Schema(description = "班次时段：早班 中班 晚班", defaultValue = "早班", example = "早班")
    private String shiftTime;

    @Schema(description = "交班人（员工ID）", defaultValue = "1", example = "1")
    private Long fromEmpId;

    @Schema(description = "接班人（员工ID）", defaultValue = "1", example = "1")
    private Long toEmpId;

    @Schema(description = "交接时钱箱现金", defaultValue = "0.00", example = "0.00")
    private BigDecimal handoverCash;

    @Schema(description = "本班销售额", defaultValue = "0.00", example = "0.00")
    private BigDecimal saleAmount;

    @Schema(description = "本班现金收款", defaultValue = "0.00", example = "0.00")
    private BigDecimal cashAmount;

    @Schema(description = "本班长款/短款差异额", defaultValue = "0.00", example = "0.00")
    private BigDecimal diffAmount;

    @Schema(description = "未结清小票/退货单号", defaultValue = "", example = "")
    private String ticketNoList;

    @Schema(description = "监交人（值班经理，员工ID）", defaultValue = "1", example = "1")
    private Long checkerEmpId;
}