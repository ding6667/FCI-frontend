package com.fci.security.inner;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

import feign.RequestInterceptor;
import feign.RequestTemplate;

/**
 * Feign 全局拦截器：为每个出站请求附加内部调用签名头。
 */
public class FeignInnerInterceptor implements RequestInterceptor {

    private final InnerSignature signature;
    private final String service;

    public FeignInnerInterceptor(InnerSignature signature, String service) {
        this.signature = signature;
        this.service = service;
    }

    @Override
    public void apply(RequestTemplate template) {
        long ts = Instant.now().getEpochSecond();
        String nonce = UUID.randomUUID().toString();
        String path = pathOf(template);
        String signed = signature.sign(service, template.method(), path, ts, nonce);
        template.removeHeader(InnerSignature.HEADER_SERVICE);
        template.removeHeader(InnerSignature.HEADER_TS);
        template.removeHeader(InnerSignature.HEADER_NONCE);
        template.removeHeader(InnerSignature.HEADER_SIG);
        template.header(InnerSignature.HEADER_SERVICE, service);
        template.header(InnerSignature.HEADER_TS, String.valueOf(ts));
        template.header(InnerSignature.HEADER_NONCE, nonce);
        template.header(InnerSignature.HEADER_SIG, signed);
    }

    private static String pathOf(RequestTemplate template) {
        String url = template.url();
        try {
            String path = URI.create(url).getPath();
            return path == null || path.isEmpty() ? url : path;
        } catch (IllegalArgumentException e) {
            int queryIndex = url.indexOf('?');
            return queryIndex >= 0 ? url.substring(0, queryIndex) : url;
        }
    }
}