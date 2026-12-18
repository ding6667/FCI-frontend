package com.fci.pur.api;

import com.fci.security.inner.FeignInnerInterceptor;
import com.fci.security.inner.InnerSignature;
import org.springframework.context.annotation.Bean;

/**
 * 采购域 Feign 客户端内部配置：注册内部签名拦截器到 Feign 子上下文。
 *
 * <p>
 * Spring Cloud OpenFeign 仅从子上下文收集 {@code RequestInterceptor}（不查父上下文），
 * 故通过 {@code @FeignClient(configuration = PurFeignInnerConfig.class)} 挂载，
 * 保证 PUR→STK 等出站调用携带内部签名头。
 * </p>
 *
 * @author fci
 */
public class PurFeignInnerConfig {

	@Bean
	public FeignInnerInterceptor purInnerSigningInterceptor(InnerSignature signature) {
		return new FeignInnerInterceptor(signature, "fci-pur");
	}

}