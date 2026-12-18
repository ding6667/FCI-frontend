package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 食安台账展示对象。
 */
@Data
public class FoodSafetyLedgerVO {

    @Schema(description = "台账ID", defaultValue = "0", example = "1")
    private Long id;

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "台账类型（INBOUND/MORNING/TEMP/DISINFECT/UNQUALIFIED/RETURN）", defaultValue = "INBOUND", example = "INBOUND")
    private String ledgerType;

    @Schema(description = "业务日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate bizDate;

    @Schema(description = "涉及SKU", defaultValue = "0", example = "1001")
    private Long skuId;

    @Schema(description = "涉及批次", defaultValue = "0", example = "2001")
    private Long batchId;

    @Schema(description = "台账内容 JSON", defaultValue = "{}", example = "{\"temperature\":4.5}")
    private String recordJson;

    @Schema(description = "记录人员工ID", defaultValue = "0", example = "1")
    private Long operatorEmpId;

    @Schema(description = "复核人员工ID", defaultValue = "0", example = "2")
    private Long checkerEmpId;

    @Schema(description = "监管核查结论（枚举：1-通过 2-限期整改 3-不合格）", defaultValue = "1", example = "1")
    private Integer checkResult;

    @Schema(description = "凭证附件地址", defaultValue = "/files/ledger/demo.jpg", example = "/files/ledger/demo.jpg")
    private String attachmentUrl;

    @Schema(description = "创建时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime createTime;
}