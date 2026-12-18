package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class WeighingSaveCmd {

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "收银台ID", defaultValue = "0", example = "1")
    private Long counterId;

    @Schema(description = "关联订单ID（逻辑外键）", defaultValue = "0", example = "1")
    private Long orderId;

    @Schema(description = "关联订单行ID（逻辑外键）", defaultValue = "0", example = "1")
    private Long orderItemId;

    @Schema(description = "SKU ID", defaultValue = "0", example = "1")
    private Long skuId;

    @Schema(description = "批次ID", defaultValue = "0", example = "1")
    private Long batchId;

    @Schema(description = "称重来源（1-店内电子秤 2-拣货复秤 3-顾客争议复秤 4-手工改重）", defaultValue = "1", example = "1")
    private Integer weighSource;

    @Schema(description = "毛重kg", defaultValue = "0.000", example = "1.500")
    private BigDecimal grossWeight;

    @Schema(description = "皮重kg", defaultValue = "0.000", example = "0.200")
    private BigDecimal tareWeight;

    @Schema(description = "计价单价 元/500g", defaultValue = "0.00", example = "9.90")
    private BigDecimal unitPrice;

    @Schema(description = "补差金额", defaultValue = "0.00", example = "0.00")
    private BigDecimal diffAmount;

    @Schema(description = "设备号", defaultValue = "SCALE-01", example = "SCALE-01")
    private String scaleNo;

    @Schema(description = "操作员ID", defaultValue = "0", example = "1")
    private Long operatorEmpId;

    @Schema(description = "手工改重审批ID", defaultValue = "0", example = "1")
    private Long approvalId;
}