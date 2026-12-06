package com.todoflow.dto;

import lombok.Data;

/**
 * 待办列表查询条件
 */
@Data
public class TodoQueryDTO {

    private long page = 1;

    private long size = 10;

    private String status;

    private String priority;

    private Long categoryId;

    private String keyword;

    /** createdAt（默认）/ dueDate */
    private String sortBy = "createdAt";

    private boolean asc = false;
}
