package com.fci.security.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fci.security.inner.FeignInnerInterceptor;
import com.fci.security.inner.InnerAuthFilter;
import com.fci.security.inner.InnerSignature;
import com.fci.security.jwt.JwkSetConfiguration;
import com.fci.security.jwt.JwtProperties;
import com.fci.security.jwt.JwtTokenService;
import com.fci.security.web.CurrentUserResolver;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * fci-security 的自动装配：服务宿主无需扫描 {@code com.fci.security}。
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(JwtProperties.class)
@Import(JwkSetConfiguration.class)
public class FciSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public InnerSignature innerSignature(@Value("${fci.inner.secret:" + InnerSignature.DEFAULT_SECRET + "}") String secret) {
        return new InnerSignature(secret);
    }

    @Bean
    @ConditionalOnMissingBean
    public CurrentUserResolver currentUserResolver(ObjectProvider<JwtTokenService> jwtTokenService) {
        return new CurrentUserResolver(jwtTokenService);
    }

    @Bean
    @ConditionalOnMissingBean
    public InnerAuthFilter innerAuthFilter(InnerSignature innerSignature, StringRedisTemplate redisTemplate,
                                           ObjectMapper objectMapper) {
        return new InnerAuthFilter(innerSignature, redisTemplate, objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnClass(name = "feign.RequestInterceptor")
    public FeignInnerInterceptor feignInnerInterceptor(InnerSignature innerSignature,
                                                       @Value("${spring.application.name:unknown}") String service) {
        return new FeignInnerInterceptor(innerSignature, service);
    }
}