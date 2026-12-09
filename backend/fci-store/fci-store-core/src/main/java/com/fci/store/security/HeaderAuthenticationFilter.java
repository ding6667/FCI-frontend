package com.fci.store.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * 把网关注入的 X-User-* / X-Store-* / X-Perms 头转换为 Spring Security 认证。
 *
 * <p>
 * 只在当前请求内生效，请求结束即清理上下文；已存在认证（如 fci-security 已完成解析）时不覆盖。
 * </p>
 */
@Component
public class HeaderAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_NAME = "X-User-Name";
    private static final String HEADER_STORE_ID = "X-Store-Id";
    private static final String HEADER_PERMS = "X-Perms";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            Long empId = parseLong(request.getHeader(HEADER_USER_ID));
            if (empId != null) {
                List<String> permissions = parsePermissions(request.getHeader(HEADER_PERMS));
                OperatorUser user = new OperatorUser(empId, request.getHeader(HEADER_USER_NAME),
                        parseLong(request.getHeader(HEADER_STORE_ID)), permissions);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(user, null,
                        permissions.stream().map(SimpleGrantedAuthority::new).toList());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static List<String> parsePermissions(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(perm -> !perm.isEmpty())
                .distinct()
                .toList();
    }
}