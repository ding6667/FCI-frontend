package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 购买评价提交入参。
 */
@Data
public class ReviewSaveCmd {

    @NotNull
    @Schema(description = "订单ID（逻辑外键）", defaultValue = "0", example = "100001")
    private Long orderId;

    @Schema(description = "订单行ID", defaultValue = "0", example = "10000101")
    private Long orderItemId;

    @NotNull
    @Schema(description = "会员ID", defaultValue = "0", example = "2001")
    private Long memberId;

    @NotNull
    @Schema(description = "SKU ID", defaultValue = "0", example = "1001")
    private Long skuId;

    @NotNull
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
}