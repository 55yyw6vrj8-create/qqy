package com.todoflow.dto;

import com.todoflow.entity.Announcement;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 公告视图对象
 */
@Data
public class AnnouncementVO {

    private Long id;
    private String title;
    private String content;
    private String status;
    private Integer top;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AnnouncementVO from(Announcement announcement) {
        AnnouncementVO vo = new AnnouncementVO();
        vo.setId(announcement.getId());
        vo.setTitle(announcement.getTitle());
        vo.setContent(announcement.getContent());
        vo.setStatus(announcement.getStatus());
        vo.setTop(announcement.getTop());
        vo.setCreatedAt(announcement.getCreatedAt());
        vo.setUpdatedAt(announcement.getUpdatedAt());
        return vo;
    }
}
