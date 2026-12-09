package com.fci.pur.config;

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
 * 采购域 OpenAPI 文档配置（直连 http://localhost:9300/swagger-ui.html）。
 *
 * @author fci
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

	@Bean
	public OpenAPI purOpenAPI() {
		return new OpenAPI()
			.info(new Info()
				.title("fci-pur 采购域")
				.description("供应商档案、询价资质、采购订单、到货验收定级与退供索赔接口（REQ-SCM-001~008）")
				.version("1.0.0"))
			.servers(List.of(new Server().url("/api/pur").description("API 网关"),
					new Server().url("http://localhost:9300").description("服务直连")))
			.components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")))
			.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
	}

}