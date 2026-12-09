package com.pathloom.controller;

import com.pathloom.common.LoginRateLimiter;
import com.pathloom.common.Result;
import com.pathloom.dto.AuthDtos;
import com.pathloom.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "账号与档案")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final LoginRateLimiter loginRateLimiter;

    public AuthController(AuthService authService, LoginRateLimiter loginRateLimiter) {
        this.authService = authService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @Operation(summary = "注册")
    @PostMapping("/register")
    public Result<AuthDtos.LoginResp> register(@Valid @RequestBody AuthDtos.RegisterReq req) {
        return Result.ok(authService.register(req));
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<AuthDtos.LoginResp> login(@Valid @RequestBody AuthDtos.LoginReq req) {
        loginRateLimiter.check(req.username());
        try {
            AuthDtos.LoginResp resp = authService.login(req);
            loginRateLimiter.reset(req.username());
            return Result.ok(resp);
        } catch (RuntimeException e) {
            loginRateLimiter.recordFailure(req.username());
            throw e;
        }
    }

    @Operation(summary = "当前用户")
    @GetMapping("/me")
    public Result<AuthDtos.UserVo> me() {
        return Result.ok(authService.me());
    }

    @Operation(summary = "更新学习档案")
    @PutMapping("/profile")
    public Result<AuthDtos.UserVo> profile(@Valid @RequestBody AuthDtos.ProfileReq req) {
        return Result.ok(authService.updateProfile(req));
    }
}
