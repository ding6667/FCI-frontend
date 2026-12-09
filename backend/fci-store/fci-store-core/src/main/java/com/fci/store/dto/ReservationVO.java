package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ReservationVO {

    @Schema(description = "主键", defaultValue = "0", example = "1")
    private Long id;

    @Schema(description = "预订单号", defaultValue = "B20261208090000001", example = "B20261208090000001")
    private String bookNo;

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "会员ID", defaultValue = "0", example = "1")
    private Long memberId;

    @Schema(description = "SKU ID", defaultValue = "0", example = "1")
    private Long skuId;

    @Schema(description = "锁定批次ID", defaultValue = "0", example = "1")
    private Long batchId;

    @Schema(description = "预订数量", defaultValue = "0.000", example = "2.000")
    private BigDecimal reserveQty;

    @Schema(description = "预估总额", defaultValue = "0.00", example = "100.00")
    private BigDecimal totalAmount;

    @Schema(description = "已收定金", defaultValue = "0.00", example = "20.00")
    private BigDecimal depositAmount;

    @Schema(description = "待收尾款", defaultValue = "0.00", example = "80.00")
    private BigDecimal balanceAmount;

    @Schema(description = "自提截止时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-10 18:00:00")
    private LocalDateTime pickupDeadline;

    @Schema(description = "自提核销码", defaultValue = "000000", example = "123456")
    private String pickupCode;

    @Schema(description = "转正后的正式订单ID", defaultValue = "0", example = "1")
    private Long orderId;

    @Schema(description = "状态（0-待付定金 1-已锁货 2-待自提 3-已核销 4-超时取消 5-违约没收）", defaultValue = "0", example = "0")
    private Integer status;

    @Schema(description = "创建时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime createTime;

    @Schema(description = "更新时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime updateTime;
}