package com.fci.stk.api;

import com.fci.security.inner.FeignInnerInterceptor;
import com.fci.security.inner.InnerSignature;
import org.springframework.context.annotation.Bean;

/**
 * 库存域 Feign 客户端内部配置：注册内部签名拦截器到 Feign 子上下文。
 *
 * <p>
 * Spring Cloud OpenFeign 仅从子上下文收集 {@code RequestInterceptor}（不查父上下文），
 * 故通过 {@code @FeignClient(configuration = StkFeignInnerConfig.class)} 挂载，
 * 保证 STK→PUR（批次追溯）等出站调用携带内部签名头。
 * </p>
 *
 * @author fci
 */
public class StkFeignInnerConfig {

	@Bean
	public FeignInnerInterceptor stkInnerSigningInterceptor(InnerSignature signature) {
		return new FeignInnerInterceptor(signature, "fci-stk");
	}

}