package com.todoflow.controller;

import com.todoflow.common.Result;
import com.todoflow.dto.LoginDTO;
import com.todoflow.dto.LoginVO;
import com.todoflow.dto.RegisterDTO;
import com.todoflow.dto.UserVO;
import com.todoflow.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：注册、登录、登出、当前用户
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.ok("注册成功", authService.register(dto));
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok("登录成功", authService.login(dto));
    }

    /** 无状态 JWT，登出只需前端丢弃令牌，这里保留接口便于前端统一调用 */
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok("已退出登录", null);
    }

    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.ok(authService.current());
    }
}
