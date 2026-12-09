package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 证照与食安台账齐证检查结果：缺证与到期预警清单。
 */
@Data
public class LicenseCheckVO {

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "业务日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate bizDate;

    @Schema(description = "证照总数", defaultValue = "0", example = "10")
    private Long totalCount;

    @Schema(description = "已过期数量", defaultValue = "0", example = "0")
    private Long expiredCount;

    @Schema(description = "到期预警数量", defaultValue = "0", example = "0")
    private Long warningCount;

    @Schema(description = "缺证与到期预警清单")
    private List<LicenseExpiryVO> licenses = new ArrayList<>();
}