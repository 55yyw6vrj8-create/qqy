package com.todoflow.dto;

import com.todoflow.entity.Category;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分类视图对象：附带待办总数与未完成数
 */
@Data
public class CategoryVO {

    private Long id;
    private String name;
    private String color;
    private Integer sortNo;
    private long todoCount;
    private long pendingCount;
    private LocalDateTime createdAt;

    public static CategoryVO from(Category category) {
        CategoryVO vo = new CategoryVO();
        vo.setId(category.getId());
        vo.setName(category.getName());
        vo.setColor(category.getColor());
        vo.setSortNo(category.getSortNo());
        vo.setCreatedAt(category.getCreatedAt());
        return vo;
    }
}
