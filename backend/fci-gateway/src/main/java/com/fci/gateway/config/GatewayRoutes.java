package com.fci.gateway.config;

import com.fci.security.jwt.JwtProperties;
import com.fci.security.jwt.JwtTokenService;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 路由本身由 {@code spring.cloud.gateway.routes}（application.yml）声明；这里只装配验证模式的令牌服务。
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(JwtProperties.class)
public class GatewayRoutes {

    @Bean
    public JwtTokenService jwtTokenService(JwtProperties jwtProperties) {
        return new JwtTokenService(jwtProperties);
    }
}