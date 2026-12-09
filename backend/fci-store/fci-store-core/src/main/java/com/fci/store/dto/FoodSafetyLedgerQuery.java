package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 食安台账分页查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FoodSafetyLedgerQuery extends BaseQuery {

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "台账类型（INBOUND/MORNING/TEMP/DISINFECT/UNQUALIFIED/RETURN）", defaultValue = "INBOUND", example = "INBOUND")
    private String ledgerType;

    @Schema(description = "业务日期起（含）", defaultValue = "2026-12-01", example = "2026-12-01")
    private LocalDate bizDateFrom;

    @Schema(description = "业务日期止（含）", defaultValue = "2026-12-31", example = "2026-12-31")
    private LocalDate bizDateTo;
}