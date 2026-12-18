package com.fci.store.security;

import java.util.List;

/**
 * 网关透传的操作人上下文（X-User-Id / X-User-Name / X-Store-Id / X-Perms）。
 */
public record OperatorUser(Long empId, String empName, Long storeId, List<String> permissions) {

    public OperatorUser {
        permissions = permissions == null ? List.of() : List.copyOf(permissions);
    }
}