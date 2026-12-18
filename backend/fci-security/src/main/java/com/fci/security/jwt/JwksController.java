package com.fci.security.jwt;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 暴露 JWKS 公钥集合。auth 经网关的 {@code /auth/**} 路由对外提供 {@code /auth/.well-known/jwks.json}，
 * 同时保留根路径以便服务内直连。
 */
@RestController
public class JwksController {

    private final JwtTokenService jwtTokenService;

    public JwksController(JwtTokenService jwtTokenService) {
        this.jwtTokenService = jwtTokenService;
    }

    @GetMapping({"/.well-known/jwks.json", "/auth/.well-known/jwks.json"})
    public Map<String, Object> jwks() {
        return jwtTokenService.jwks();
    }
}