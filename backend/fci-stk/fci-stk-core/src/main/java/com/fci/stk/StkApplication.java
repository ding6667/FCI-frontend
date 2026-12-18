package com.fci.stk;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 库存域服务启动类（端口 9200）。
 *
 * <p>
 * 只扫描本服务包；实体位于 {@code com.fci.stk.entity}，默认扫描即覆盖；
 * fci-common 的过滤器/异常处理器与 fci-security 的内部签名组件通过各自的
 * {@code AutoConfiguration.imports} 装配，与 fci-employee 保持一致。
 * </p>
 */
@SpringBootApplication(scanBasePackages = "com.fci.stk")
@EnableFeignClients(basePackages = "com.fci")
@EntityScan(basePackages = "com.fci.stk.entity")

public class StkApplication {

	public static void main(String[] args) {
		SpringApplication.run(StkApplication.class, args);
	}

}