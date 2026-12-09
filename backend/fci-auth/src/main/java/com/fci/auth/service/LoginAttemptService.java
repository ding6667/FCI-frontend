package com.fci.auth.service;

import java.time.Duration;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * 登录失败计数与锁定：{@code fci:auth:fail:{username}} 连续 5 次 → {@code fci:auth:lock:{username}} 30 分钟。
 */
@Service
public class LoginAttemptService {

    static final int MAX_FAILURES = 5;
    static final Duration FAILURE_TTL = Duration.ofMinutes(30);
    static final Duration LOCK_TTL = Duration.ofMinutes(30);

    private static final String FAIL_KEY_PREFIX = "fci:auth:fail:";
    private static final String LOCK_KEY_PREFIX = "fci:auth:lock:";

    private final StringRedisTemplate redisTemplate;

    public LoginAttemptService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void ensureNotLocked(String username) {
        if (Boolean.TRUE.equals(redisTemplate.hasKey(LOCK_KEY_PREFIX + username))) {
            throw new BizException(ErrorCode.AUTH_003);
        }
    }

    public void recordFailure(String username) {
        String failKey = FAIL_KEY_PREFIX + username;
        Long failures = redisTemplate.opsForValue().increment(failKey);
        if (failures != null && failures == 1L) {
            redisTemplate.expire(failKey, FAILURE_TTL);
        }
        if (failures != null && failures >= MAX_FAILURES) {
            redisTemplate.opsForValue().set(LOCK_KEY_PREFIX + username, "1", LOCK_TTL);
            redisTemplate.delete(failKey);
        }
    }

    public void reset(String username) {
        redisTemplate.delete(FAIL_KEY_PREFIX + username);
    }
}