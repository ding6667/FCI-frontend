package com.fci.auth.service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fci.auth.dto.LoginCmd;
import com.fci.auth.dto.LoginVO;
import com.fci.auth.dto.RefreshCmd;
import com.fci.auth.dto.UserInfo;
import com.fci.common.api.ApiResult;
import com.fci.employee.api.dto.LoadUserResponse;
import com.fci.employee.api.dto.RemoteUser;
import com.fci.employee.api.service.RemoteEmployeeService;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.security.jwt.JwtProperties;
import com.fci.security.jwt.JwtTokenService;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 登录、刷新、登出。
 *
 * <p>刷新令牌为不透明 UUID，Redis 键 {@code fci:auth:refresh:{token}} 存 empId；刷新时读取登录快照
 * {@code fci:auth:user:{empId}} 重建令牌声明，避免刷新链路再次依赖员工服务。
 */
@Service
public class AuthService {

    private static final String REFRESH_KEY_PREFIX = "fci:auth:refresh:";
    private static final String USER_KEY_PREFIX = "fci:auth:user:";
    private static final String BCRYPT_PREFIX = "{bcrypt}";

    private final RemoteEmployeeService remoteEmployeeService;
    private final LoginAttemptService loginAttemptService;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties jwtProperties;
    private final StringRedisTemplate redisTemplate;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public AuthService(RemoteEmployeeService remoteEmployeeService, LoginAttemptService loginAttemptService,
                       JwtTokenService jwtTokenService, JwtProperties jwtProperties,
                       StringRedisTemplate redisTemplate, PasswordEncoder passwordEncoder, ObjectMapper objectMapper) {
        this.remoteEmployeeService = remoteEmployeeService;
        this.loginAttemptService = loginAttemptService;
        this.jwtTokenService = jwtTokenService;
        this.jwtProperties = jwtProperties;
        this.redisTemplate = redisTemplate;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    public LoginVO login(LoginCmd command) {
        String username = command.username().trim();
        loginAttemptService.ensureNotLocked(username);

        RemoteUser user = loadUser(username);
        if (user == null || user.empId() == null) {
            loginAttemptService.recordFailure(username);
            throw new BizException(ErrorCode.AUTH_001);
        }
        if (user.status() == null || user.status() != 1) {
            throw new BizException(ErrorCode.AUTH_003);
        }
        if (!passwordMatches(command.password(), user.pwdHash())) {
            loginAttemptService.recordFailure(username);
            throw new BizException(ErrorCode.AUTH_001);
        }

        loginAttemptService.reset(username);
        Duration refreshTtl = refreshTtl();
        String refreshToken = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(REFRESH_KEY_PREFIX + refreshToken, String.valueOf(user.empId()), refreshTtl);
        cacheUser(user, refreshTtl);
        return toLoginVO(user, refreshToken);
    }

    public LoginVO refresh(RefreshCmd command) {
        String refreshToken = command.refreshToken().trim();
        String empId = redisTemplate.opsForValue().get(REFRESH_KEY_PREFIX + refreshToken);
        if (empId == null || empId.isBlank()) {
            throw new BizException(ErrorCode.AUTH_004);
        }
        RemoteUser user = readCachedUser(empId);
        if (user == null) {
            throw new BizException(ErrorCode.AUTH_004);
        }
        if (user.status() == null || user.status() != 1) {
            throw new BizException(ErrorCode.AUTH_003);
        }
        return toLoginVO(user, refreshToken);
    }

    public void logout(RefreshCmd command) {
        String refreshToken = command.refreshToken().trim();
        if (!refreshToken.isEmpty()) {
            redisTemplate.delete(REFRESH_KEY_PREFIX + refreshToken);
        }
    }

    private LoginVO toLoginVO(RemoteUser user, String refreshToken) {
        List<String> permissions = user.permissions() == null ? List.of() : List.copyOf(user.permissions());
        String accessToken = jwtTokenService.sign(user.empId(), user.empName(), user.storeId(), user.roles(),
                permissions);
        long expiresIn = jwtProperties.getAccessTtl() == null ? 1800L : jwtProperties.getAccessTtl().getSeconds();
        return new LoginVO(accessToken, refreshToken, expiresIn,
                new UserInfo(user.empId(), user.empName(), user.storeId()), permissions);
    }

    private RemoteUser loadUser(String account) {
        LoadUserResponse response = remoteEmployeeService.loadUser(account);
        if (response == null || !ApiResult.SUCCESS_CODE.equals(response.code())) {
            return null;
        }
        return response.data();
    }

    private boolean passwordMatches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || storedHash.isBlank()) {
            return false;
        }
        String hash = storedHash.startsWith(BCRYPT_PREFIX) ? storedHash.substring(BCRYPT_PREFIX.length()) : storedHash;
        try {
            return passwordEncoder.matches(rawPassword, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private void cacheUser(RemoteUser user, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(USER_KEY_PREFIX + user.empId(),
                    objectMapper.writeValueAsString(user), ttl);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("登录快照序列化失败", e);
        }
    }

    private RemoteUser readCachedUser(String empId) {
        String json = redisTemplate.opsForValue().get(USER_KEY_PREFIX + empId);
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, RemoteUser.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private Duration refreshTtl() {
        return jwtProperties.getRefreshTtl() == null ? Duration.ofDays(7) : jwtProperties.getRefreshTtl();
    }
}