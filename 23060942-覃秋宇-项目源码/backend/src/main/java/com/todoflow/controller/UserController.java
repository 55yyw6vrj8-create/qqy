package com.todoflow.controller;

import com.todoflow.common.Result;
import com.todoflow.dto.PasswordDTO;
import com.todoflow.dto.ProfileDTO;
import com.todoflow.dto.UserVO;
import com.todoflow.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 个人中心接口：修改资料、修改密码
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    @PutMapping("/me")
    public Result<UserVO> updateProfile(@Valid @RequestBody ProfileDTO dto) {
        return Result.ok("资料已更新", authService.updateProfile(dto));
    }

    @PutMapping("/me/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordDTO dto) {
        authService.changePassword(dto);
        return Result.ok("密码已修改", null);
    }
}
