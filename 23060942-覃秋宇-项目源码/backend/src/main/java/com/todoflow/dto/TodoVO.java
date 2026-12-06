package com.todoflow.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 待办视图对象：附带分类名称/色值与逾期标记，前端无需二次查询
 */
@Data
public class TodoVO {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private String categoryColor;
    private String title;
    private String content;
    private String status;
    private String priority;
    private LocalDateTime dueDate;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean overdue;
}
