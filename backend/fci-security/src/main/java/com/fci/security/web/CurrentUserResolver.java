package com.fci.security.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.security.jwt.JwtTokenService;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 当前用户解析：网关注入的 {@code X-User-*} 头优先（受信路径），否则回退解析 Bearer 令牌。
 */
public class CurrentUserResolver {

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_NAME = "X-User-Name";
    public static final String HEADER_STORE_ID = "X-Store-Id";
    public static final String HEADER_PERMS = "X-Perms";

    private static final String BEARER_PREFIX = "Bearer ";

    private final ObjectProvider<JwtTokenService> jwtTokenService;

    public CurrentUserResolver(ObjectProvider<JwtTokenService> jwtTokenService) {
        this.jwtTokenService = jwtTokenService;
    }

    public CurrentUser resolve(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String userId = request.getHeader(HEADER_USER_ID);
        if (userId != null && !userId.isBlank()) {
            Long empId = parseLong(userId);
            if (empId == null) {
                return null;
            }
            return new CurrentUser(empId, decodeName(request.getHeader(HEADER_USER_NAME)),
                    parseLong(request.getHeader(HEADER_STORE_ID)), parsePermissions(request.getHeader(HEADER_PERMS)));
        }
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        JwtTokenService tokenService = jwtTokenService.getIfAvailable();
        if (tokenService == null || authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        try {
            JwtTokenService.TokenPayload payload = tokenService.parse(authorization.substring(BEARER_PREFIX.length()).trim());
            return new CurrentUser(payload.empId(), payload.name(), payload.storeId(), payload.permissions());
        } catch (RuntimeException e) {
            return null;
        }
    }

    public CurrentUser current() {
        ServletRequestAttributes attributes = requestAttributes();
        return attributes == null ? null : resolve(attributes.getRequest());
    }

    public CurrentUser require() {
        CurrentUser currentUser = current();
        if (currentUser == null) {
            throw new BizException(ErrorCode.COMMON_401);
        }
        return currentUser;
    }

    private static ServletRequestAttributes requestAttributes() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes : null;
    }

    private static Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static List<String> parsePermissions(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(permission -> !permission.isEmpty())
                .toList();
    }

    /**
     * 网关对非 ASCII 名称做了 URL 编码，避免 HTTP 头按 ISO-8859-1 传输时乱码。
     */
    private static String decodeName(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return value;
        }
    }
}