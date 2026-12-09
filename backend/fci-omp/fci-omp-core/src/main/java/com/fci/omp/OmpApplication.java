package com.fci.omp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 线上商城域服务启动类（端口 9400）。
 *
 * <p>
 * 只扫描本服务包；fci-common 与 fci-security 的组件通过各自的
 * {@code AutoConfiguration.imports} 装配。
 * </p>
 */
@SpringBootApplication(scanBasePackages = "com.fci.omp")
public class OmpApplication {

	public static void main(String[] args) {
		SpringApplication.run(OmpApplication.class, args);
	}

}