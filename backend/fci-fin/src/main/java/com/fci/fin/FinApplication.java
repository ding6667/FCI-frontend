package com.fci.fin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 账务与经营分析域启动类（端口 9102，库 fci_fin）。
 *
 * <p>
 * 只扫描本服务包；fci-common 与 fci-security 的组件通过 {@code AutoConfiguration.imports} 装配。
 * </p>
 *
 * @author 韩德沛 2400580417
 */
@SpringBootApplication(scanBasePackages = "com.fci.fin")
@MapperScan("com.fci.fin.mapper")
public class FinApplication {

	public static void main(String[] args) {
		SpringApplication.run(FinApplication.class, args);
	}

}
