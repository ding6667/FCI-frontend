package com.fci.fin.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 直连 Swagger（http://localhost:9102/swagger-ui.html）。
 *
 * @author fci-fin
 */
@Configuration
public class FinOpenApiConfig {

	@Bean
	public OpenAPI finOpenApi() {
		return new OpenAPI()
			.info(new Info().title("FCI FIN 账务与经营分析")
				.description("支付、发票、对账、商品成本与 BI 指标。内部接口 /inner/fin/** 需服务间签名。")
				.version("1.0.0"))
			.components(new Components()
				.addSecuritySchemes("X-User-Id", header("X-User-Id", "网关注入的员工 ID，例如 1001"))
				.addSecuritySchemes("X-Perms", header("X-Perms", "权限码，逗号分隔，例如 fin:payment:manage")))
			.addSecurityItem(new SecurityRequirement().addList("X-User-Id"))
			.addSecurityItem(new SecurityRequirement().addList("X-Perms"));
	}

	private static SecurityScheme header(String name, String description) {
		return new SecurityScheme()
			.type(SecurityScheme.Type.APIKEY)
			.in(SecurityScheme.In.HEADER)
			.name(name)
			.description(description);
	}

}
