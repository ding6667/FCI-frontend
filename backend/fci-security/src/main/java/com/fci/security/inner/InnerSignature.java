package com.fci.security.inner;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 内部调用签名：{@code Base64(HmacSHA256(service|method|path|ts|nonce, secret))}。
 */
public class InnerSignature {

    public static final String DEFAULT_SECRET = "fci-inner-secret-please-change";
    public static final String HEADER_SERVICE = "X-Inner-Service";
    public static final String HEADER_TS = "X-Inner-Ts";
    public static final String HEADER_NONCE = "X-Inner-Nonce";
    public static final String HEADER_SIG = "X-Inner-Sig";

    private static final long TIME_WINDOW_SECONDS = 300L;

    private final byte[] secret;

    public InnerSignature(String secret) {
        this.secret = Objects.requireNonNull(secret, "secret").getBytes(StandardCharsets.UTF_8);
    }

    public String sign(String service, String method, String path, long ts, String nonce) {
        return Base64.getEncoder().encodeToString(hmac(service, method, path, ts, nonce));
    }

    public boolean verify(String service, String method, String path, String ts, String nonce, String signature) {
        if (isBlank(service) || isBlank(method) || isBlank(path) || isBlank(ts) || isBlank(nonce)
                || isBlank(signature)) {
            return false;
        }
        long timestamp;
        try {
            timestamp = Long.parseLong(ts.trim());
        } catch (NumberFormatException e) {
            return false;
        }
        long now = Instant.now().getEpochSecond();
        if (timestamp <= 0 || timestamp < now - TIME_WINDOW_SECONDS || timestamp > now + TIME_WINDOW_SECONDS) {
            return false;
        }
        byte[] provided;
        try {
            provided = Base64.getDecoder().decode(signature.trim());
        } catch (IllegalArgumentException e) {
            return false;
        }
        return MessageDigest.isEqual(hmac(service, method, path, timestamp, nonce), provided);
    }

    private byte[] hmac(String service, String method, String path, long ts, String nonce) {
        String payload = service + "|" + normalizeMethod(method) + "|" + path + "|" + ts + "|" + nonce;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("内部签名计算失败", e);
        }
    }

    private static String normalizeMethod(String method) {
        return method == null ? "" : method.toUpperCase(java.util.Locale.ROOT);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}