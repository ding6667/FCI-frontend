package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class WeighCmd {

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "收银台ID", defaultValue = "0", example = "1")
    private Long counterId;

    @Schema(description = "关联订单ID（挂单时非空）", defaultValue = "0", example = "1")
    private Long orderId;

    @Schema(description = "SKU ID", defaultValue = "0", example = "1")
    private Long skuId;

    @Schema(description = "批次ID", defaultValue = "0", example = "1")
    private Long batchId;

    @Schema(description = "毛重kg", defaultValue = "0.000", example = "1.500")
    private BigDecimal grossWeight;

    @Schema(description = "皮重kg", defaultValue = "0.000", example = "0.200")
    private BigDecimal tareWeight;

    @Schema(description = "计价单价 元/500g", defaultValue = "0.00", example = "9.90")
    private BigDecimal unitPrice;

    @Schema(description = "电子秤设备号", defaultValue = "SCALE-01", example = "SCALE-01")
    private String scaleNo;

    @Schema(description = "操作员ID", defaultValue = "0", example = "1")
    private Long operatorEmpId;
}