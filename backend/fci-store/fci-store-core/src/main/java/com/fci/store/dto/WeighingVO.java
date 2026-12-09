package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class WeighingVO {

    @Schema(description = "主键", defaultValue = "0", example = "1")
    private Long id;

    @Schema(description = "称重流水号", defaultValue = "W20261208090000001", example = "W20261208090000001")
    private String weighNo;

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "收银台ID", defaultValue = "0", example = "1")
    private Long counterId;

    @Schema(description = "关联订单ID", defaultValue = "0", example = "1")
    private Long orderId;

    @Schema(description = "关联订单行ID", defaultValue = "0", example = "1")
    private Long orderItemId;

    @Schema(description = "SKU ID", defaultValue = "0", example = "1")
    private Long skuId;

    @Schema(description = "批次ID", defaultValue = "0", example = "1")
    private Long batchId;

    @Schema(description = "称重来源", defaultValue = "1", example = "1")
    private Integer weighSource;

    @Schema(description = "毛重kg", defaultValue = "0.000", example = "1.500")
    private BigDecimal grossWeight;

    @Schema(description = "皮重kg", defaultValue = "0.000", example = "0.200")
    private BigDecimal tareWeight;

    @Schema(description = "净重kg", defaultValue = "0.000", example = "1.300")
    private BigDecimal netWeight;

    @Schema(description = "计价单价 元/500g", defaultValue = "0.00", example = "9.90")
    private BigDecimal unitPrice;

    @Schema(description = "计价金额", defaultValue = "0.00", example = "12.87")
    private BigDecimal calcAmount;

    @Schema(description = "补差金额", defaultValue = "0.00", example = "0.00")
    private BigDecimal diffAmount;

    @Schema(description = "是否超出补差阈值（0-否 1-是）", defaultValue = "0", example = "0")
    private Integer diffFlag;

    @Schema(description = "设备号", defaultValue = "SCALE-01", example = "SCALE-01")
    private String scaleNo;

    @Schema(description = "操作员ID", defaultValue = "0", example = "1")
    private Long operatorEmpId;

    @Schema(description = "手工改重审批ID", defaultValue = "0", example = "1")
    private Long approvalId;

    @Schema(description = "称重时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime createTime;
}