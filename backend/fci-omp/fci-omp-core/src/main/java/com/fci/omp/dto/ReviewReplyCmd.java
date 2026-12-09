package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 门店回复评价入参。
 */
@Data
public class ReviewReplyCmd {

    @NotBlank
    @Schema(description = "门店回复内容", defaultValue = "感谢您的评价，我们会持续改进", example = "感谢您的评价，我们会持续改进")
    private String replyContent;
}