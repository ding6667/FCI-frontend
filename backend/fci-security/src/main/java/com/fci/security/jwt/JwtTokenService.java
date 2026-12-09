package com.fci.security.jwt;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

/**
 * RS256 令牌签发与校验。
 *
 * <p>签发模式（{@code keystorePath} 非空）：首次使用时在目录下生成 {@code jwt-private.pem}（PKCS#8）与
 * {@code jwt-public.pem}（X.509），已存在则直接加载；验证模式（{@code keystorePath} 为空）：只读取
 * {@code fci.jwt.public-key-path} 指定的公钥，用于网关在 auth 尚未生成密钥时启动的场景。
 */
public class JwtTokenService {

    public static final String CLAIM_NAME = "name";
    public static final String CLAIM_STORE_ID = "storeId";
    public static final String CLAIM_ROLES = "roles";
    public static final String CLAIM_PERMS = "perms";

    private static final String PRIVATE_KEY_FILE = "jwt-private.pem";
    private static final String PUBLIC_KEY_FILE = "jwt-public.pem";
    private static final long CLOCK_SKEW_SECONDS = 60L;
    private static final Duration PUBLIC_KEY_WAIT = Duration.ofSeconds(30);
    private static final long PUBLIC_KEY_RETRY_MILLIS = 300L;

    private final JwtProperties properties;
    private final Path keystoreDir;

    private volatile KeyMaterial keyMaterial;

    public JwtTokenService(JwtProperties properties) {
        this(properties, null);
    }

    public JwtTokenService(JwtProperties properties, String keystorePath) {
        this.properties = Objects.requireNonNull(properties, "properties");
        this.keystoreDir = keystorePath == null || keystorePath.isBlank() ? null : Path.of(keystorePath);
    }

    public String sign(long empId, String name, Long storeId, List<String> roles, List<String> permissions) {
        KeyMaterial material = material();
        if (material.privateKey() == null) {
            throw new IllegalStateException("当前 JwtTokenService 处于验证模式，无法签发令牌");
        }
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(String.valueOf(empId))
                .issuer(properties.getIssuer())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(accessTtl())))
                .jwtID(UUID.randomUUID().toString())
                .claim(CLAIM_NAME, name)
                .claim(CLAIM_STORE_ID, storeId)
                .claim(CLAIM_ROLES, roles == null ? List.of() : roles)
                .claim(CLAIM_PERMS, permissions == null ? List.of() : permissions)
                .build();
        JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(material.kid())
                .type(JOSEObjectType.JWT)
                .build();
        SignedJWT jwt = new SignedJWT(header, claims);
        try {
            jwt.sign(new RSASSASigner(material.privateKey()));
        } catch (JOSEException e) {
            throw new IllegalStateException("JWT 签发失败", e);
        }
        return jwt.serialize();
    }

    /**
     * 校验签名、有效期与签发方；任何失败都抛出 {@code AUTH_004}。
     */
    public TokenPayload parse(String token) {
        if (token == null || token.isBlank()) {
            throw new BizException(ErrorCode.AUTH_004);
        }
        KeyMaterial material = material();
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!jwt.verify(new RSASSAVerifier(material.publicKey()))) {
                throw new BizException(ErrorCode.AUTH_004);
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date expiration = claims.getExpirationTime();
            if (expiration == null
                    || expiration.toInstant().isBefore(Instant.now().minusSeconds(CLOCK_SKEW_SECONDS))) {
                throw new BizException(ErrorCode.AUTH_004);
            }
            String issuer = properties.getIssuer();
            if (issuer != null && !issuer.isBlank() && !issuer.equals(claims.getIssuer())) {
                throw new BizException(ErrorCode.AUTH_004);
            }
            return new TokenPayload(
                    parseEmpId(claims.getSubject()),
                    claims.getStringClaim(CLAIM_NAME),
                    claims.getLongClaim(CLAIM_STORE_ID),
                    claims.getStringListClaim(CLAIM_ROLES),
                    claims.getStringListClaim(CLAIM_PERMS),
                    claims.getJWTID());
        } catch (ParseException | JOSEException e) {
            throw new BizException(ErrorCode.AUTH_004);
        }
    }

    /**
     * JWKS（仅公钥），供网关或其它服务拉取。
     */
    public Map<String, Object> jwks() {
        KeyMaterial material = material();
        RSAKey rsaKey = new RSAKey.Builder(material.publicKey())
                .keyID(material.kid())
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .build();
        return new JWKSet(rsaKey.toPublicJWK()).toJSONObject();
    }

    public record TokenPayload(long empId, String name, Long storeId, List<String> roles,
                               List<String> permissions, String jti) {
    }

    private record KeyMaterial(PrivateKey privateKey, RSAPublicKey publicKey, String kid) {
    }

    private Duration accessTtl() {
        Duration ttl = properties.getAccessTtl();
        return ttl == null ? Duration.ofMinutes(30) : ttl;
    }

    private KeyMaterial material() {
        KeyMaterial current = keyMaterial;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (keyMaterial == null) {
                keyMaterial = keystoreDir != null ? loadOrGenerate(keystoreDir) : loadPublicOnly();
            }
            return keyMaterial;
        }
    }

    private KeyMaterial loadOrGenerate(Path dir) {
        Path privatePath = dir.resolve(PRIVATE_KEY_FILE);
        Path publicPath = dir.resolve(PUBLIC_KEY_FILE);
        try {
            Files.createDirectories(dir);
            if (Files.exists(privatePath)) {
                PrivateKey privateKey = parsePrivateKey(Files.readAllBytes(privatePath));
                PublicKey publicKey;
                if (Files.exists(publicPath)) {
                    publicKey = parsePublicKey(Files.readAllBytes(publicPath));
                } else {
                    publicKey = derivePublicKey(privateKey);
                    writeAtomically(publicPath, encodePem("PUBLIC KEY", publicKey.getEncoded()));
                }
                return new KeyMaterial(privateKey, (RSAPublicKey) publicKey, kid(publicKey));
            }

            KeyPair keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
            // 先写私钥再写公钥：并发启动时以先落盘者为准，后写者读到已存在的文件即复用。
            if (writeAtomically(privatePath, encodePem("PRIVATE KEY", keyPair.getPrivate().getEncoded()))) {
                writeAtomically(publicPath, encodePem("PUBLIC KEY", keyPair.getPublic().getEncoded()));
                return new KeyMaterial(keyPair.getPrivate(), (RSAPublicKey) keyPair.getPublic(),
                        kid(keyPair.getPublic()));
            }
            return loadOrGenerate(dir);
        } catch (IOException | GeneralSecurityException e) {
            throw new IllegalStateException("加载或生成 JWT 密钥失败: " + dir, e);
        }
    }

    private KeyMaterial loadPublicOnly() {
        String configured = properties.getPublicKeyPath();
        if (configured == null || configured.isBlank()) {
            throw new IllegalStateException("未配置 fci.jwt.public-key-path，且未开启密钥生成目录");
        }
        Path path = Path.of(configured);
        if (Files.isDirectory(path)) {
            path = path.resolve(PUBLIC_KEY_FILE);
        }
        try {
            PublicKey publicKey = parsePublicKey(awaitPublicKeyPem(path));
            return new KeyMaterial(null, (RSAPublicKey) publicKey, kid(publicKey));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("读取 JWT 公钥失败: " + path, e);
        }
    }

    /**
     * auth 可能晚于 gateway 启动，按契约最多等待 30s 让共享卷上的公钥出现。
     */
    private byte[] awaitPublicKeyPem(Path path) {
        long deadline = System.nanoTime() + PUBLIC_KEY_WAIT.toNanos();
        while (true) {
            if (Files.exists(path)) {
                try {
                    return Files.readAllBytes(path);
                } catch (IOException e) {
                    throw new IllegalStateException("读取 JWT 公钥失败: " + path, e);
                }
            }
            if (System.nanoTime() >= deadline) {
                throw new BizException(ErrorCode.COMMON_500, "JWT 公钥尚未就绪: " + path);
            }
            try {
                Thread.sleep(PUBLIC_KEY_RETRY_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BizException(ErrorCode.COMMON_500, "等待 JWT 公钥被中断");
            }
        }
    }

    private static long parseEmpId(String subject) {
        if (subject == null || subject.isBlank()) {
            throw new BizException(ErrorCode.AUTH_004);
        }
        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCode.AUTH_004);
        }
    }

    private static PrivateKey parsePrivateKey(byte[] pem) throws GeneralSecurityException {
        byte[] der = decodePem(pem);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
    }

    private static PublicKey parsePublicKey(byte[] pem) throws GeneralSecurityException {
        byte[] der = decodePem(pem);
        return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
    }

    private static PublicKey derivePublicKey(PrivateKey privateKey) throws GeneralSecurityException {
        if (privateKey instanceof RSAPrivateCrtKey crtKey) {
            return KeyFactory.getInstance("RSA")
                    .generatePublic(new RSAPublicKeySpec(crtKey.getModulus(), crtKey.getPublicExponent()));
        }
        throw new GeneralSecurityException("私钥不含 RSA CRT 参数，无法推导公钥");
    }

    private static String kid(PublicKey publicKey) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(publicKey.getEncoded());
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("计算 JWT kid 失败", e);
        }
    }

    private static byte[] decodePem(byte[] pem) {
        String content = new String(pem, StandardCharsets.US_ASCII)
                .replaceAll("-----[A-Z ]+-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(content);
    }

    private static byte[] encodePem(String type, byte[] der) {
        String base64 = Base64.getMimeEncoder(64, new byte[] {'\n'}).encodeToString(der);
        return ("-----BEGIN " + type + "-----\n" + base64 + "\n-----END " + type + "-----\n")
                .getBytes(StandardCharsets.US_ASCII);
    }

    /**
     * @return true 表示本次写入生效；false 表示目标已存在（并发启动时另一实例先落盘）。
     */
    private static boolean writeAtomically(Path target, byte[] content) throws IOException {
        Path temp = target.resolveSibling(target.getFileName() + ".tmp-" + UUID.randomUUID());
        Files.write(temp, content);
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (FileAlreadyExistsException e) {
            return false;
        } catch (AtomicMoveNotSupportedException e) {
            try {
                Files.copy(temp, target, StandardCopyOption.COPY_ATTRIBUTES);
                return true;
            } catch (FileAlreadyExistsException exists) {
                return false;
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}