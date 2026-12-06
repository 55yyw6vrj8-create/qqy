package com.todoflow.dto;

import lombok.Data;

/**
 * 管理员查询用户的分页与筛选条件
 */
@Data
public class UserQueryDTO {

    private long page = 1;

    private long size = 10;

    private String keyword;

    private String role;

    private Integer status;
}
