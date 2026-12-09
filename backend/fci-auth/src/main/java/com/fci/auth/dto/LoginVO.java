package com.fci.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "登录结果")
public record LoginVO(@Schema(description = "访问令牌") String accessToken,
                      @Schema(description = "刷新令牌") String refreshToken,
                      @Schema(description = "访问令牌有效期（秒）") long expiresIn,
                      @Schema(description = "用户信息") UserInfo user,
                      @Schema(description = "权限码集合") List<String> permissions) {
}