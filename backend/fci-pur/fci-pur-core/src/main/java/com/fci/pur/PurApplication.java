package com.fci.pur;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 采购域服务启动类（端口 9300）。
 *
 * <p>
 * 实体位于本模块 {@code com.fci.pur.entity}，默认扫描即覆盖；fci-common 的过滤器/异常处理器
 * 与 fci-security 的内部签名组件通过各自的 {@code AutoConfiguration.imports} 装配。
 * </p>
 */
@SpringBootApplication(scanBasePackages = "com.fci.pur")
@EnableFeignClients(basePackages = "com.fci")
public class PurApplication {

	public static void main(String[] args) {
		SpringApplication.run(PurApplication.class, args);
	}

}