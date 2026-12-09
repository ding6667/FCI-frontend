package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 配送区域保存入参。
 */
@Data
public class DeliveryAreaSaveCmd {

    @NotNull
    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @NotBlank
    @Schema(description = "区域编码（街道/网格级）", defaultValue = "AREA001", example = "AREA001")
    private String areaCode;

    @NotBlank
    @Schema(description = "区域名称", defaultValue = "中山路商圈", example = "中山路商圈")
    private String areaName;

    @Schema(description = "电子围栏坐标串", defaultValue = "[]", example = "[[110.28,25.27],[110.29,25.27],[110.29,25.28],[110.28,25.28]]")
    private String polygonJson;

    @Schema(description = "直线半径兜底（公里）", defaultValue = "0.00", example = "3.00")
    private BigDecimal radiusKm;

    @Schema(description = "配送费", defaultValue = "0.00", example = "3.00")
    private BigDecimal deliveryFee;

    @Schema(description = "免配送费门槛", defaultValue = "0.00", example = "39.00")
    private BigDecimal freeThreshold;

    @Schema(description = "承诺时长分钟", defaultValue = "45", example = "45")
    private Integer promiseMinutes;

    @Schema(description = "高峰时段承诺时长（分钟）", defaultValue = "0", example = "60")
    private Integer peakPromiseMinutes;

    @Schema(description = "运力策略（SELF_FIRST/COMPARE/THIRD_ONLY）", defaultValue = "SELF_FIRST", example = "SELF_FIRST")
    private String riderStrategy;

    @Schema(description = "可约时段", defaultValue = "09:00-21:00", example = "09:00-21:00")
    private String timeSlots;

    @Schema(description = "状态（枚举：0-关闭 1-开放）", defaultValue = "1", example = "1")
    private Integer status;
}