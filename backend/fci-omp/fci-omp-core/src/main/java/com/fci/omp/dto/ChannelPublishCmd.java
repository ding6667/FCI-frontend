package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 渠道 publish 入参。
 */
@Data
public class ChannelPublishCmd {

    @NotNull
    @Schema(description = "SKU ID", defaultValue = "1001", example = "1001")
    private Long skuId;

    @NotNull
    @Schema(description = "门店 ID", defaultValue = "1", example = "1")
    private Long storeId;
}