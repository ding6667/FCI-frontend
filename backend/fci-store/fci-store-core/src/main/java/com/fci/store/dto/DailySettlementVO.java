package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class DailySettlementVO {

    @Schema(description = "主键", defaultValue = "0", example = "1")
    private Long id;

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "收银台ID", defaultValue = "0", example = "1")
    private Long counterId;

    @Schema(description = "营业日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate bizDate;

    @Schema(description = "订单笔数", defaultValue = "0", example = "100")
    private Integer orderCount;

    @Schema(description = "应收合计", defaultValue = "0.00", example = "1000.00")
    private BigDecimal receivableAmount;

    @Schema(description = "实收合计", defaultValue = "0.00", example = "999.50")
    private BigDecimal receivedAmount;

    @Schema(description = "现金", defaultValue = "0.00", example = "300.00")
    private BigDecimal cashAmount;

    @Schema(description = "微信", defaultValue = "0.00", example = "400.00")
    private BigDecimal wechatAmount;

    @Schema(description = "支付宝", defaultValue = "0.00", example = "299.50")
    private BigDecimal alipayAmount;

    @Schema(description = "三方平台代收", defaultValue = "0.00", example = "0.00")
    private BigDecimal platformAmount;

    @Schema(description = "当日退款", defaultValue = "0.00", example = "0.00")
    private BigDecimal refundAmount;

    @Schema(description = "差异＝实收-应收", defaultValue = "0.00", example = "-0.50")
    private BigDecimal diffAmount;

    @Schema(description = "差异分级（1-平账 2-复核平账 3-挂账上报）", defaultValue = "1", example = "1")
    private Integer diffLevel;

    @Schema(description = "差异原因", defaultValue = "无", example = "无")
    private String diffReason;

    @Schema(description = "当班收银员ID", defaultValue = "0", example = "1")
    private Long cashierEmpId;

    @Schema(description = "值班经理复核ID", defaultValue = "0", example = "2")
    private Long checkerEmpId;

    @Schema(description = "挂账上报审批ID", defaultValue = "0", example = "1")
    private Long approvalId;

    @Schema(description = "签字版日结单地址", defaultValue = "https://example.com/sign.png", example = "https://example.com/sign.png")
    private String signUrl;

    @Schema(description = "状态（0-待结 1-已平账 2-复核已平 3-挂账待核）", defaultValue = "0", example = "0")
    private Integer status;

    @Schema(description = "创建时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime createTime;

    @Schema(description = "更新时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime updateTime;
}