package com.todoflow.entity;
 
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
 
import java.time.LocalDateTime;
 
/**
 * 待办事项表
 */
@Data
@TableName("t_todo")
public class Todo {
 
    @TableId(type = IdType.AUTO)
    private Long id;
 
    /** 所属用户，数据级隔离的键 */
    private Long userId;
 
    private Long categoryId;
 
    private String title;
 
    private String content;
 
    /** TODO 待办 / DOING 进行中 / DONE 已完成 */
    private String status;
 
    /** LOW 低 / MEDIUM 中 / HIGH 高 */
    private String priority;
 
    private LocalDateTime dueDate;
 
    /** 完成时间：统计与连续完成天数依赖该字段 */
    private LocalDateTime completedAt;
 
    @TableLogic
    private Integer deleted;
 
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
 
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
