package com.fci.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 单行访问日志；user 取自网关注入的 X-User-Id（网关会剥离客户端伪造值）。
 */
public class AccessLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AccessLogFilter.class);

    public static final String USER_HEADER = "X-User-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long cost = (System.nanoTime() - start) / 1_000_000L;
            String user = request.getHeader(USER_HEADER);
            log.info("method={} path={} status={} cost={}ms user={}",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), cost,
                    user == null || user.isBlank() ? "-" : user);
        }
    }
}