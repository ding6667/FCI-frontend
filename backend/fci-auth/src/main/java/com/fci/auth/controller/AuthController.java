package com.fci.auth.controller;

import com.fci.auth.dto.LoginCmd;
import com.fci.auth.dto.LoginVO;
import com.fci.auth.dto.RefreshCmd;
import com.fci.auth.service.AuthService;
import com.fci.common.api.ApiResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "认证中心")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public ApiResult<LoginVO> login(@Valid @RequestBody LoginCmd command) {
        return ApiResult.ok(authService.login(command));
    }

    @Operation(summary = "刷新令牌")
    @PostMapping("/refresh")
    public ApiResult<LoginVO> refresh(@Valid @RequestBody RefreshCmd command) {
        return ApiResult.ok(authService.refresh(command));
    }

    @Operation(summary = "登出")
    @PostMapping("/logout")
    public ApiResult<Void> logout(@Valid @RequestBody RefreshCmd command) {
        authService.logout(command);
        return ApiResult.ok();
    }
}