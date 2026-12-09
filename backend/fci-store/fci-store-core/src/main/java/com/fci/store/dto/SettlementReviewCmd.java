package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class SettlementReviewCmd {

    @Schema(description = "值班经理复核ID", defaultValue = "0", example = "2")
    private Long checkerEmpId;

    @Schema(description = "差异原因", defaultValue = "无", example = "长款已补录")
    private String diffReason;

    @Schema(description = "签字版日结单地址", defaultValue = "https://example.com/sign.png", example = "https://example.com/sign.png")
    private String signUrl;

    @Schema(description = "挂账上报审批ID", defaultValue = "0", example = "1")
    private Long approvalId;
}