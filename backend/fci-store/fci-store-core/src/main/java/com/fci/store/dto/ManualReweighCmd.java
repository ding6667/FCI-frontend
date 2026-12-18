package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ManualReweighCmd {

    @Schema(description = "修正后净重kg", defaultValue = "0.000", example = "1.200")
    private BigDecimal netWeight;

    @Schema(description = "审批单号（超阈值必传）", defaultValue = "0", example = "1")
    private Long approvalId;
}