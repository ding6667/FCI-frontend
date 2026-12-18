package com.fci.security.jwt;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code fci.jwt.*} 配置：签发方、访问令牌与刷新令牌有效期、验证侧公钥路径。
 */
@ConfigurationProperties(prefix = "fci.jwt")
public class JwtProperties {

    private String issuer = "fci";

    private Duration accessTtl = Duration.ofMinutes(30);

    private Duration refreshTtl = Duration.ofDays(7);

    /**
     * 仅验证模式的公钥路径（网关使用）；签发方通过 fci.security.keystore-path 管理密钥对。
     */
    private String publicKeyPath;

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public Duration getAccessTtl() {
        return accessTtl;
    }

    public void setAccessTtl(Duration accessTtl) {
        this.accessTtl = accessTtl;
    }

    public Duration getRefreshTtl() {
        return refreshTtl;
    }

    public void setRefreshTtl(Duration refreshTtl) {
        this.refreshTtl = refreshTtl;
    }

    public String getPublicKeyPath() {
        return publicKeyPath;
    }

    public void setPublicKeyPath(String publicKeyPath) {
        this.publicKeyPath = publicKeyPath;
    }
}