package com.fci.stk.config;

import com.fci.stk.security.HeaderAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * 库存域安全配置：认证头由网关注入，服务端不做表单登录，权限由 {@code @PreAuthorize} 判定。
 *
 * @author fci
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class StkSecurityConfig {

	private final HeaderAuthenticationFilter headerAuthenticationFilter;

	@Bean
	public SecurityFilterChain stkSecurityFilterChain(HttpSecurity http) throws Exception {
		http.csrf(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
			.addFilterBefore(headerAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

}