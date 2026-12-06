package com.todoflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 公告新增/编辑参数
 */
@Data
public class AnnouncementDTO {

    @NotBlank(message = "公告标题不能为空")
    @Size(max = 100, message = "公告标题不能超过 100 字")
    private String title;

    private String content;

    /** PUBLISHED / DRAFT，默认 PUBLISHED */
    private String status;

    /** 1 置顶 / 0 普通 */
    private Integer top;
}
