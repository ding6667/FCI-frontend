package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class CounterVO {

    @Schema(description = "收银台ID", defaultValue = "1", example = "1")
    private Long id;

    @Schema(description = "门店ID", defaultValue = "1", example = "1")
    private Long storeId;

    @Schema(description = "收银台编号", defaultValue = "A01", example = "A01")
    private String counterCode;

    @Schema(description = "收银台名称", defaultValue = "一号收银台", example = "一号收银台")
    private String counterName;

    @Schema(description = "类型：1-人工 2-自助 3-移动POS", defaultValue = "1", example = "1")
    private Integer counterType;

    @Schema(description = "POS 终端号", defaultValue = "POS001", example = "POS001")
    private String deviceNo;

    @Schema(description = "电子秤编号", defaultValue = "SC001", example = "SC001")
    private String scaleNo;

    @Schema(description = "小票打印机编号", defaultValue = "PR001", example = "PR001")
    private String printerNo;

    @Schema(description = "是否支持离线收银：0-否 1-是", defaultValue = "0", example = "0")
    private Integer offlineCapable;

    @Schema(description = "状态：0-停用 1-可用 2-故障", defaultValue = "1", example = "1")
    private Integer status;
}