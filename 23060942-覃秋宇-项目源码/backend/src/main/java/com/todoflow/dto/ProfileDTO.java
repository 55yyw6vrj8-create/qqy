package com.todoflow.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改资料请求参数
 */
@Data
public class ProfileDTO {

    @Size(max = 32, message = "昵称长度不能超过 32 位")
    private String nickname;

    @Size(max = 64, message = "邮箱长度不能超过 64 位")
    private String email;

    @Size(max = 255, message = "头像地址过长")
    private String avatar;
}
