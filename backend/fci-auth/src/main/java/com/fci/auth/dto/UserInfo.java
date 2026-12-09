package com.fci.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "用户信息")
public record UserInfo(@Schema(description = "员工ID") Long id,
                       @Schema(description = "姓名") String name,
                       @Schema(description = "所属门店ID") Long storeId) {
}