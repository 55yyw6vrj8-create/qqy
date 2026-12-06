package com.todoflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.todoflow.common.BusinessException;
import com.todoflow.common.PageResult;
import com.todoflow.common.UserContext;
import com.todoflow.dto.UserQueryDTO;
import com.todoflow.dto.UserVO;
import com.todoflow.entity.User;
import com.todoflow.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户管理服务（仅管理员）：分页、启停账号、重置密码
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public PageResult<UserVO> page(UserQueryDTO query) {
        LambdaQueryWrapper<User> wrapper = Wrappers.<User>lambdaQuery();

        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like(User::getUsername, kw).or().like(User::getNickname, kw));
        }
        if (query.getRole() != null && !query.getRole().isBlank()) {
            wrapper.eq(User::getRole, query.getRole());
        }
        if (query.getStatus() != null) {
            wrapper.eq(User::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(User::getCreatedAt);

        Page<User> page = userMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<UserVO> records = page.getRecords().stream()
                .map(UserVO::from)
                .collect(Collectors.toList());
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 启停账号：不允许管理员禁用自己，避免把自己锁在门外
     */
    @Transactional
    public UserVO changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(400, "状态值不合法，只能是 0 或 1");
        }
        User user = requireUser(id);
        if (status == 0 && user.getId().equals(UserContext.getUserId())) {
            throw new BusinessException(400, "不能禁用当前登录的管理员账号");
        }
        user.setStatus(status);
        userMapper.updateById(user);
        return UserVO.from(userMapper.selectById(id));
    }

    /**
     * 重置密码：管理员无需知道原密码
     */
    @Transactional
    public void resetPassword(Long id, String newPassword) {
        if (newPassword == null || newPassword.isBlank() || newPassword.length() < 6) {
            throw new BusinessException(400, "新密码长度不能少于 6 位");
        }
        User user = requireUser(id);
        user.setPassword(encoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    private User requireUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }
}
