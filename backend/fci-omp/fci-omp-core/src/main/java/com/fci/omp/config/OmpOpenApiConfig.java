package com.fci.omp.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class OmpOpenApiConfig {

	@Bean
	public OpenAPI ompOpenAPI() {
		return new OpenAPI()
			.info(new Info()
				.title("fci-omp 线上商城")
				.description("第三方平台、商品映射、渠道可售量、配送范围与评价")
				.version("1.0.0"))
			.servers(List.of(new Server().url("/api/omp").description("API 网关")))
			.components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")))
			.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
	}
}