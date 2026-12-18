package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class ShiftChangeCmd {

    @Schema(description = "新负责人（员工ID）", defaultValue = "1", example = "1")
    private Long newEmpId;

    @Schema(description = "换班原因", defaultValue = "临时顶班", example = "临时顶班")
    private String reason;

    @Schema(description = "审批单ID", defaultValue = "0", example = "0")
    private Long approvalId;
}