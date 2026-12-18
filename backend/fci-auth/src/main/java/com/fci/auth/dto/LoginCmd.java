package com.fci.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "登录入参")
public record LoginCmd(@Schema(description = "用户名（工号 / 登录名 / 手机号）",
                       example = "1001",
                       defaultValue = "1001")
                       @NotBlank(message = "用户名不能为空") String username,
                       @Schema(description = "口令",
                       example = "123456",
                       defaultValue = "123456")
                       @NotBlank(message = "口令不能为空") String password) {
}