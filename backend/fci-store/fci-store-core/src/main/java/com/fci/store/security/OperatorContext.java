package com.fci.store.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

/**
 * 当前登录人读取入口，只在请求线程内有效。
 *
 * <p>
 * 认证对象由 {@link HeaderAuthenticationFilter} 依据网关透传头写入；未经网关直连时为空，
 * 业务侧据此按「无登录态」处理。
 * </p>
 */
public final class OperatorContext {

    private OperatorContext() {
    }

    public static OperatorUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof OperatorUser user)) {
            return null;
        }
        return user;
    }

    public static Long currentEmpId() {
        OperatorUser user = currentUser();
        return user == null ? null : user.empId();
    }

    public static Long currentStoreId() {
        OperatorUser user = currentUser();
        return user == null ? null : user.storeId();
    }

    public static List<String> permissions() {
        OperatorUser user = currentUser();
        if (user != null) {
            return user.permissions();
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return List.of();
        }
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }

    public static boolean hasPermission(String permCode) {
        return permCode != null && permissions().contains(permCode);
    }
}