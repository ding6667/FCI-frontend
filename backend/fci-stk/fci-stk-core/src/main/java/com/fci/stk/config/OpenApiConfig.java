package com.fci.stk.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 库存域 OpenAPI 文档配置（直连 http://localhost:9200/swagger-ui.html）。
 *
 * @author fci
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

	@Bean
	public OpenAPI stkOpenAPI() {
		return new OpenAPI()
			.info(new Info()
				.title("fci-stk 库存域")
				.description("批次效期、库存锁定与扣减、调拨、盘点与报损转制接口（REQ-INV-001~009）")
				.version("1.0.0"))
			.servers(List.of(new Server().url("/api/stk").description("API 网关"),
					new Server().url("http://localhost:9200").description("服务直连")))
			.components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")))
			.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
	}

}