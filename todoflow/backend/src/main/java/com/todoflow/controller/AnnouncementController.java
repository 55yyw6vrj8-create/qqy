package com.todoflow.controller;

import com.todoflow.common.Result;
import com.todoflow.dto.AnnouncementVO;
import com.todoflow.service.AnnouncementService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 公告公开读取接口：登录页与工作台都会用到，无需令牌
 */
@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private final AnnouncementService announcementService;

    @GetMapping("/public")
    public Result<List<AnnouncementVO>> publicList() {
        return Result.ok(announcementService.publicList());
    }
}
