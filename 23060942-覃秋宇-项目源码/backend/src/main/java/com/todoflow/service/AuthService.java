package com.todoflow.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.todoflow.common.BusinessException;
import com.todoflow.common.UserContext;
import com.todoflow.dto.LoginDTO;
import com.todoflow.dto.LoginVO;
import com.todoflow.dto.PasswordDTO;
import com.todoflow.dto.ProfileDTO;
import com.todoflow.dto.RegisterDTO;
import com.todoflow.dto.UserVO;
import com.todoflow.entity.User;
import com.todoflow.mapper.UserMapper;
import com.todoflow.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 认证服务：注册、登录、当前用户、改资料、改密码
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /**
     * 注册：用户名唯一，密码经 BCrypt 散列后落库
     */
    @Transactional
    public UserVO register(RegisterDTO dto) {
        String username = dto.getUsername().trim();
        Long exists = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BusinessException(400, "用户名已被占用");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname() == null || dto.getNickname().isBlank()
                ? username : dto.getNickname().trim());
        user.setEmail(dto.getEmail());
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);

        return UserVO.from(userMapper.selectById(user.getId()));
    }

    /**
     * 登录：密码错误统一返回 400，账号被禁用返回 403
     */
    public LoginVO login(LoginDTO dto) {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, dto.getUsername().trim()));
        if (user == null || !encoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(400, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }

        LoginVO vo = new LoginVO();
        vo.setToken(jwtUtil.generate(user.getId(), user.getUsername(), user.getRole()));
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRole(user.getRole());
        vo.setAvatar(user.getAvatar());
        return vo;
    }

    /**
     * 当前登录用户资料
     */
    public UserVO current() {
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null) {
            throw new BusinessException(401, "登录状态已失效，请重新登录");
        }
        return UserVO.from(user);
    }

    /**
     * 修改资料：只允许改昵称、邮箱、头像
     */
    @Transactional
    public UserVO updateProfile(ProfileDTO dto) {
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null) {
            throw new BusinessException(401, "登录状态已失效，请重新登录");
        }
        if (dto.getNickname() != null) {
            user.setNickname(dto.getNickname().trim());
        }
        if (dto.getEmail() != null) {
            user.setEmail(dto.getEmail().trim());
        }
        if (dto.getAvatar() != null) {
            user.setAvatar(dto.getAvatar());
        }
        userMapper.updateById(user);
        return UserVO.from(userMapper.selectById(user.getId()));
    }

    /**
     * 修改密码：校验原密码，成功后旧令牌仍可用至过期（无状态 JWT 的取舍）
     */
    @Transactional
    public void changePassword(PasswordDTO dto) {
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null) {
            throw new BusinessException(401, "登录状态已失效，请重新登录");
        }
        if (!encoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(400, "原密码不正确");
        }
        if (encoder.matches(dto.getNewPassword(), user.getPassword())) {
            throw new BusinessException(400, "新密码不能与原密码相同");
        }
        user.setPassword(encoder.encode(dto.getNewPassword()));
        userMapper.updateById(user);
    }
}
