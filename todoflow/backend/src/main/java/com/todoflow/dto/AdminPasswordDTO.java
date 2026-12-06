package com.todoflow.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员重置密码请求参数
 */
@Data
public class AdminPasswordDTO {

    @Size(min = 6, max = 32, message = "新密码长度需在 6-32 位之间")
    private String newPassword;
}
