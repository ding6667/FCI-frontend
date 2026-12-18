package com.fci.crm.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.fci.crm.security.HeaderAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.time.LocalDateTime;

/**
 * CRM 域装配：无状态安全链、MyBatis-Plus 分页与审计字段填充。
 *
 * <p>认证头由网关注入，服务端不做表单登录，权限由 {@code @PreAuthorize} 判定。</p>
 *
 * @author fci-crm
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class CrmModuleConfig {

	private final HeaderAuthenticationFilter headerAuthenticationFilter;

	@Bean
	public SecurityFilterChain crmSecurityFilterChain(HttpSecurity http) throws Exception {
		http.csrf(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
			.addFilterBefore(headerAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	/**
	 * 单库分页插件；CRM 只读写 fci_crm，不跨库 JOIN。
	 */
	@Bean
	public MybatisPlusInterceptor mybatisPlusInterceptor() {
		MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
		interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
		return interceptor;
	}

	@Bean
	public MetaObjectHandler crmMetaObjectHandler() {
		return new CrmMetaObjectHandler();
	}

	/**
	 * 只填 createTime / updateTime 与逻辑删除默认值，实体缺字段时自动跳过。
	 */
	static class CrmMetaObjectHandler implements MetaObjectHandler {

		@Override
		public void insertFill(MetaObject metaObject) {
			LocalDateTime now = LocalDateTime.now();
			setIfPresent(metaObject, "createTime", now);
			setIfPresent(metaObject, "updateTime", now);
			if (metaObject.hasSetter("isDeleted") && metaObject.getValue("isDeleted") == null) {
				metaObject.setValue("isDeleted", 0);
			}
		}

		@Override
		public void updateFill(MetaObject metaObject) {
			setIfPresent(metaObject, "updateTime", LocalDateTime.now());
		}

		private static void setIfPresent(MetaObject metaObject, String fieldName, LocalDateTime value) {
			if (metaObject.hasSetter(fieldName)) {
				metaObject.setValue(fieldName, value);
			}
		}

	}

}
