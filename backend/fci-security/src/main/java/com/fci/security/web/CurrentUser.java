package com.fci.security.web;

import java.util.List;

/**
 * 下游服务解析出的当前登录用户。
 */
public record CurrentUser(long empId, String name, Long storeId, List<String> permissions) {

    public CurrentUser {
        permissions = permissions == null ? List.of() : List.copyOf(permissions);
    }

    public boolean hasPermission(String permission) {
        return permission != null && permissions.contains(permission);
    }
}