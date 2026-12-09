package com.fci.gateway.filter;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.security.jwt.JwtTokenService;

import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 全局过滤器：
 * <ol>
 *   <li>生成/透传 {@code X-Trace-Id}；</li>
 *   <li>剥离外部 {@code X-Inner-*} 头；</li>
 *   <li>白名单（默认 {@code /auth/**}）直接放行，其余校验 Bearer RS256 令牌；</li>
 *   <li>校验通过后注入 {@code X-User-Id/X-User-Name/X-Store-Id/X-Perms}。</li>
 * </ol>
 */
@Component
public class JwtAuthGatewayFilter implements GlobalFilter, Ordered {

    public static final String HEADER_TRACE_ID = "X-Trace-Id";
    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_NAME = "X-User-Name";
    public static final String HEADER_STORE_ID = "X-Store-Id";
    public static final String HEADER_PERMS = "X-Perms";

    private static final String INNER_HEADER_PREFIX = "X-Inner-";
    private static final String AUTHORIZATION = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenService jwtTokenService;
    private final ObjectMapper objectMapper;
    private final List<String> whitelist;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public JwtAuthGatewayFilter(JwtTokenService jwtTokenService, ObjectMapper objectMapper,
                                @Value("${fci.gateway.whitelist:/auth/**}") String whitelist) {
        this.jwtTokenService = jwtTokenService;
        this.objectMapper = objectMapper;
        this.whitelist = Arrays.stream(whitelist.split(","))
                .map(String::trim)
                .filter(pattern -> !pattern.isEmpty())
                .toList();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String traceId = normalizeTraceId(request.getHeaders().getFirst(HEADER_TRACE_ID));
        exchange.getResponse().getHeaders().set(HEADER_TRACE_ID, traceId);

        ServerHttpRequest sanitized = request.mutate()
                .headers(headers -> {
                    removeInnerHeaders(headers);
                    headers.set(HEADER_TRACE_ID, traceId);
                })
                .build();

        if (isWhitelisted(request.getURI().getPath())) {
            return chain.filter(exchange.mutate().request(sanitized).build());
        }

        String authorization = request.getHeaders().getFirst(AUTHORIZATION);
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return writeError(exchange, ErrorCode.AUTH_004, traceId);
        }
        JwtTokenService.TokenPayload payload;
        try {
            payload = jwtTokenService.parse(authorization.substring(BEARER_PREFIX.length()).trim());
        } catch (BizException e) {
            ErrorCode errorCode = ErrorCode.fromCode(e.getCode());
            return writeError(exchange, errorCode == null ? ErrorCode.AUTH_004 : errorCode, traceId);
        } catch (RuntimeException e) {
            return writeError(exchange, ErrorCode.AUTH_004, traceId);
        }

        ServerHttpRequest authenticated = sanitized.mutate()
                .headers(headers -> {
                    headers.set(HEADER_USER_ID, String.valueOf(payload.empId()));
                    if (payload.name() != null) {
                        // HTTP 头按 ISO-8859-1 传输，中文名需编码；下游 CurrentUserResolver 负责解码。
                        headers.set(HEADER_USER_NAME, URLEncoder.encode(payload.name(), StandardCharsets.UTF_8));
                    }
                    if (payload.storeId() != null) {
                        headers.set(HEADER_STORE_ID, String.valueOf(payload.storeId()));
                    }
                    headers.set(HEADER_PERMS, String.join(",",
                            payload.permissions() == null ? List.of() : payload.permissions()));
                })
                .build();
        return chain.filter(exchange.mutate().request(authenticated).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }

    private boolean isWhitelisted(String path) {
        return whitelist.stream().anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    private static String normalizeTraceId(String traceId) {
        return traceId == null || traceId.isBlank() ? UUID.randomUUID().toString().replace("-", "") : traceId;
    }

    private static void removeInnerHeaders(HttpHeaders headers) {
        List<String> innerHeaders = headers.keySet().stream()
                .filter(name -> name.regionMatches(true, 0, INNER_HEADER_PREFIX, 0, INNER_HEADER_PREFIX.length()))
                .toList();
        innerHeaders.forEach(headers::remove);
    }

    private Mono<Void> writeError(ServerWebExchange exchange, ErrorCode errorCode, String traceId) {
        ServerHttpResponse response = exchange.getResponse();
        HttpStatus status = errorCode.getHttpStatus() == null ? HttpStatus.UNAUTHORIZED : errorCode.getHttpStatus();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String previousTraceId = MDC.get("traceId");
        MDC.put("traceId", traceId);
        byte[] body;
        try {
            Map<String, Object> rendered = new LinkedHashMap<>();
            ApiResult<Void> result = ApiResult.fail(errorCode.getCode(), errorCode.getMessage());
            rendered.put("code", result.getCode());
            rendered.put("message", result.getMessage());
            rendered.put("data", null);
            rendered.put("traceId", result.getTraceId());
            body = objectMapper.writeValueAsBytes(rendered);
        } catch (Exception e) {
            body = new byte[0];
        } finally {
            if (previousTraceId == null) {
                MDC.remove("traceId");
            } else {
                MDC.put("traceId", previousTraceId);
            }
        }
        DataBuffer buffer = response.bufferFactory().wrap(body);
        return response.writeWith(Mono.just(buffer));
    }
}