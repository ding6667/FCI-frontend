package com.fci.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "刷新令牌入参")
public record RefreshCmd(@Schema(description = "refreshToken（示例值仅供联调，实际值由登录接口返回）",
                         example = "demo-refresh-token",
                         defaultValue = "demo-refresh-token")
                         @NotBlank(message = "refreshToken 不能为空") String refreshToken) {
}