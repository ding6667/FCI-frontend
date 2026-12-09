package com.fci.pur.config;

import com.fci.security.inner.FeignInnerInterceptor;
import com.fci.security.inner.InnerSignature;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 采购域 Feign 客户端内部签名拦截器（注册到 Feign 子上下文）。
 *
 * <p>
 * Spring Cloud OpenFeign 仅从子上下文收集 {@code RequestInterceptor}（不查父上下文），
 * 故由 api 模块 {@code @FeignClient(configuration = PurFeignInnerConfig.class)} 挂载；
 * 内部接口路径已完整写入方法级映射（不使用 path 属性），拦截器阶段即可取到全路径签名。
 * </p>
 *
 * @author fci
 */
@Configuration(proxyBeanMethods = false)
public class PurFeignInnerConfig {

	@Bean
	public RequestInterceptor purInnerSigningInterceptor(InnerSignature signature) {
		return new FeignInnerInterceptor(signature, "fci-pur");
	}

}