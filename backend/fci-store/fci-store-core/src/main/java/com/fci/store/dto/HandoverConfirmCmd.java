package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class HandoverConfirmCmd {

    @Schema(description = "交接班记录ID", defaultValue = "1", example = "1")
    private Long id;

    @Schema(description = "接班人（员工ID）", defaultValue = "1", example = "1")
    private Long toEmpId;

    @Schema(description = "交接现金", defaultValue = "0.00", example = "0.00")
    private BigDecimal handoverCash;

    @Schema(description = "本班销售额", defaultValue = "0.00", example = "0.00")
    private BigDecimal saleAmount;

    @Schema(description = "本班现金收款", defaultValue = "0.00", example = "0.00")
    private BigDecimal cashAmount;

    @Schema(description = "本班长款/短款差异额", defaultValue = "0.00", example = "0.00")
    private BigDecimal diffAmount;

    @Schema(description = "监交人（员工ID）", defaultValue = "1", example = "1")
    private Long checkerEmpId;

    @Schema(description = "未结清小票/退货单", defaultValue = "", example = "")
    private String ticketNoList;
}