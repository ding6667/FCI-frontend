package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 门店证照保存入参。
 */
@Data
public class StoreLicenseSaveCmd {

    @NotNull
    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @NotBlank
    @Schema(description = "证照类型（BUSINESS/FOOD/METER/FIRE/HEALTH）", defaultValue = "FOOD", example = "FOOD")
    private String licenseType;

    @NotBlank
    @Schema(description = "证照编号", defaultValue = "JY1234567890", example = "JY1234567890")
    private String licenseNo;

    @Schema(description = "发证机关", defaultValue = "桂林市市场监督管理局", example = "桂林市市场监督管理局")
    private String issueOrg;

    @Schema(description = "生效日", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate validFrom;

    @NotNull
    @Schema(description = "到期日", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate validTo;

    @NotBlank
    @Schema(description = "扫描件地址", defaultValue = "/files/license/demo.pdf", example = "/files/license/demo.pdf")
    private String fileUrl;

    @Schema(description = "校验状态（枚举：0-待验 1-有效 2-过期 3-缺失）", defaultValue = "1", example = "1")
    private Integer verifyStatus;

    @Schema(description = "门店最近自查日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate lastCheckDate;

    @Schema(description = "监管部门最近检查日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate regulatorCheckDate;

    @Schema(description = "到期预警天数", defaultValue = "60", example = "60")
    private Integer warnDays;
}