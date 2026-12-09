package com.fci.security.inner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fci.common.api.ApiResult;
import com.fci.common.exception.ErrorCode;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 校验 {@code /inner/**} 请求签名与 nonce 唯一性；失败统一 403 {@code COMMON_503}。
 */
@Order(Ordered.HIGHEST_PRECEDENCE + 30)
public class InnerAuthFilter extends OncePerRequestFilter {

    private static final String NONCE_KEY_PREFIX = "fci:inner:nonce:";
    private static final Duration NONCE_TTL = Duration.ofMinutes(5);
    private static final String INNER_PATH_PREFIX = "/inner/";

    private final InnerSignature signature;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public InnerAuthFilter(InnerSignature signature, StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.signature = signature;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(INNER_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        ErrorCode rejection = validate(request);
        if (rejection != null) {
            reject(response, rejection);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private ErrorCode validate(HttpServletRequest request) {
        String service = request.getHeader(InnerSignature.HEADER_SERVICE);
        String ts = request.getHeader(InnerSignature.HEADER_TS);
        String nonce = request.getHeader(InnerSignature.HEADER_NONCE);
        String signed = request.getHeader(InnerSignature.HEADER_SIG);
        if (!signature.verify(service, request.getMethod(), request.getRequestURI(), ts, nonce, signed)) {
            return ErrorCode.COMMON_503;
        }
        try {
            Boolean fresh = redisTemplate.opsForValue()
                    .setIfAbsent(NONCE_KEY_PREFIX + nonce, "1", NONCE_TTL);
            return Boolean.TRUE.equals(fresh) ? null : ErrorCode.COMMON_503;
        } catch (DataAccessException e) {
            // 无法记录 nonce 时按拒绝处理，避免重放窗口。
            return ErrorCode.COMMON_503;
        }
    }

    private void reject(HttpServletResponse response, ErrorCode errorCode) throws IOException {
        response.setStatus(errorCode.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), ApiResult.fail(errorCode.getCode(), errorCode.getMessage()));
    }
}