package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 购买评价展示对象。
 */
@Data
public class ReviewVO {

    @Schema(description = "主键ID", defaultValue = "0", example = "1")
    private Long id;

    @Schema(description = "订单ID（逻辑外键）", defaultValue = "0", example = "100001")
    private Long orderId;

    @Schema(description = "订单行ID", defaultValue = "0", example = "10000101")
    private Long orderItemId;

    @Schema(description = "会员ID", defaultValue = "0", example = "2001")
    private Long memberId;

    @Schema(description = "SKU ID", defaultValue = "0", example = "1001")
    private Long skuId;

    @Schema(description = "门店ID", defaultValue = "0", example = "1")
    private Long storeId;

    @Schema(description = "品质评分（1~5）", defaultValue = "5", example = "5")
    private Integer scoreQuality;

    @Schema(description = "配送评分（1~5）", defaultValue = "5", example = "5")
    private Integer scoreDelivery;

    @Schema(description = "服务评分（1~5）", defaultValue = "5", example = "5")
    private Integer scoreService;

    @Schema(description = "评价内容", defaultValue = "", example = "水果很新鲜，配送很快")
    private String content;

    @Schema(description = "图片地址列表", defaultValue = "[]", example = "[\"https://img.example.com/1.jpg\"]")
    private String imageJson;

    @Schema(description = "问题类型（BAD_FRUIT/SHORT_WEIGHT/DAMAGE/NONE）", defaultValue = "NONE", example = "NONE")
    private String issueType;

    @Schema(description = "自动转生成的售后工单ID", defaultValue = "0", example = "3001")
    private Long ticketId;

    @Schema(description = "门店回复", defaultValue = "", example = "感谢您的评价，我们会持续改进")
    private String replyContent;

    @Schema(description = "回复时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime replyTime;

    @Schema(description = "是否展示（1-展示 0-隐藏）", defaultValue = "1", example = "1")
    private Integer visibleFlag;

    @Schema(description = "创建时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime createTime;

    @Schema(description = "更新时间", defaultValue = "2026-12-08 09:00:00", example = "2026-12-08 09:00:00")
    private LocalDateTime updateTime;
}