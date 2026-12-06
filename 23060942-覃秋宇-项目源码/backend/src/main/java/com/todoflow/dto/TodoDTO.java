package com.todoflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 待办新增/编辑参数
 */
@Data
public class TodoDTO {

    private Long categoryId;

    @NotBlank(message = "待办标题不能为空")
    @Size(max = 100, message = "待办标题不能超过 100 字")
    private String title;

    @Size(max = 2000, message = "待办描述不能超过 2000 字")
    private String content;

    /** TODO / DOING / DONE，为空时默认 TODO */
    private String status;

    /** LOW / MEDIUM / HIGH，为空时默认 MEDIUM */
    private String priority;

    private LocalDateTime dueDate;
}
