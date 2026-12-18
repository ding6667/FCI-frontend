package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 门店档案保存入参。
 */
@Data
public class StoreSaveCmd {

    @NotBlank
    @Schema(description = "门店编码，全局唯一", defaultValue = "GX001", example = "GX001")
    private String storeCode;

    @NotBlank
    @Schema(description = "门店名称", defaultValue = "桂林中山店", example = "桂林中山店")
    private String storeName;

    @NotBlank
    @Schema(description = "所属区域", defaultValue = "华南", example = "华南")
    private String region;

    @NotBlank
    @Schema(description = "门店地址", defaultValue = "桂林市中山中路1号", example = "桂林市中山中路1号")
    private String address;

    @Schema(description = "经度", defaultValue = "0.00", example = "110.290000")
    private BigDecimal longitude;

    @Schema(description = "纬度", defaultValue = "0.00", example = "25.280000")
    private BigDecimal latitude;

    @Schema(description = "联系电话", defaultValue = "0773-1234567", example = "0773-1234567")
    private String contactPhone;

    @Schema(description = "门店类型（枚举：1-直营 2-加盟 3-前置仓）", defaultValue = "1", example = "1")
    private Integer storeType;

    @Schema(description = "营业面积（㎡）", defaultValue = "0.00", example = "120.00")
    private BigDecimal areaM2;

    @Schema(description = "营业时段", defaultValue = "07:30-22:00", example = "07:30-22:00")
    private String businessHours;

    @Schema(description = "开业日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate openDate;

    @Schema(description = "店长员工ID", defaultValue = "0", example = "1")
    private Long managerEmpId;

    @Schema(description = "是否支持配送（1-是 0-否）", defaultValue = "1", example = "1")
    private Integer supportsDelivery;

    @Schema(description = "是否支持自提（1-是 0-否）", defaultValue = "1", example = "1")
    private Integer supportsPickup;

    @Schema(description = "状态（枚举：0-停业 1-营业 2-筹备中）", defaultValue = "1", example = "1")
    private Integer status;
}