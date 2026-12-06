package com.todoflow.dto;

import lombok.Data;

/**
 * 登录响应：令牌 + 身份信息
 */
@Data
public class LoginVO {

    private String token;
    private Long id;
    private String username;
    private String nickname;
    private String role;
    private String avatar;
}
