package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 证照到期预警条目。
 */
@Data
public class LicenseExpiryVO {

    @Schema(description = "证照ID", defaultValue = "0", example = "1")
    private Long id;

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "证照类型（BUSINESS/FOOD/METER/FIRE/HEALTH）", defaultValue = "FOOD", example = "FOOD")
    private String licenseType;

    @Schema(description = "证照编号", defaultValue = "JY1234567890", example = "JY1234567890")
    private String licenseNo;

    @Schema(description = "到期日", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate validTo;

    @Schema(description = "距到期天数（负值表示已过期）", defaultValue = "0", example = "30")
    private Long daysToExpire;

    @Schema(description = "到期预警天数", defaultValue = "60", example = "60")
    private Integer warnDays;

    @Schema(description = "是否已过期", defaultValue = "false", example = "false")
    private Boolean expired;

    @Schema(description = "是否即将到期预警", defaultValue = "true", example = "true")
    private Boolean warning;
}