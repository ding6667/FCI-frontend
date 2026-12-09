package com.fci.security.jwt;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 令牌签发与 JWKS 端点装配。仅在配置了 {@code fci.jwt.access-ttl} 的签发方（auth）生效；
 * 网关与员工域不加载生成密钥的能力。
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "fci.jwt", name = "access-ttl")
public class JwkSetConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JwtTokenService jwtTokenService(JwtProperties properties,
                                           @Value("${fci.security.keystore-path:./keys}") String keystorePath) {
        return new JwtTokenService(properties, keystorePath);
    }

    @Bean
    @ConditionalOnMissingBean
    public JwksController jwksController(JwtTokenService jwtTokenService) {
        return new JwksController(jwtTokenService);
    }
}