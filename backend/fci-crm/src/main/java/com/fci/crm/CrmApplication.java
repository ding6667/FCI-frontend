package com.fci.crm;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 会员经营与促销域启动类（端口 9101，库 fci_crm）。
 *
 * <p>
 * 只扫描本服务包；fci-common 与 fci-security 的组件通过 {@code AutoConfiguration.imports} 装配。
 * </p>
 *
 * @author fci-crm
 */
@SpringBootApplication(scanBasePackages = "com.fci.crm")
@MapperScan("com.fci.crm.mapper")
public class CrmApplication {

	public static void main(String[] args) {
		SpringApplication.run(CrmApplication.class, args);
	}

}
