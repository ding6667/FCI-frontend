package com.fci.employee;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 员工域服务启动类（端口 9100）。
 *
 * <p>
 * 只扫描本服务包；fci-common 的过滤器/异常处理器与 fci-security 的内部签名组件通过各自的
 * {@code AutoConfiguration.imports} 装配，避免误加载 auth 的 JWKS 控制器。
 * 门店主数据归属 fci-store，员工侧经 {@code com.fci.store.api} 的 Feign 客户端只读获取。
 * </p>
 */
@SpringBootApplication(scanBasePackages = "com.fci.employee")
@EnableFeignClients(basePackages = "com.fci.store.api")
public class EmployeeApplication {

	public static void main(String[] args) {
		SpringApplication.run(EmployeeApplication.class, args);
	}

}