package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class DiffHandleCmd {

    @Schema(description = "差异原因，必填", defaultValue = "无", example = "长款已补录")
    private String reason;

    @Schema(description = "复核人ID", defaultValue = "0", example = "2")
    private Long approverEmpId;
}