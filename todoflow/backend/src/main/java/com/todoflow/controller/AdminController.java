package com.todoflow.controller;

import com.todoflow.common.PageResult;
import com.todoflow.common.Result;
import com.todoflow.dto.AdminPasswordDTO;
import com.todoflow.dto.AnnouncementDTO;
import com.todoflow.dto.AnnouncementVO;
import com.todoflow.dto.UserQueryDTO;
import com.todoflow.dto.UserVO;
import com.todoflow.security.RequireRole;
import com.todoflow.service.AnnouncementService;
import com.todoflow.service.StatsService;
import com.todoflow.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 管理员接口：用户管理、平台统计、公告维护
 * 类上的 @RequireRole 由 AuthInterceptor 统一校验，普通用户访问返回 403
 */
@RestController
@RequestMapping("/api/admin")
@RequireRole("ADMIN")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final AnnouncementService announcementService;
    private final StatsService statsService;

    /** 用户分页：支持关键字、角色、状态筛选 */
    @GetMapping("/users")
    public Result<PageResult<UserVO>> users(UserQueryDTO query) {
        return Result.ok(userService.page(query));
    }

    /** 启停账号：status=1 正常，status=0 禁用 */
    @PutMapping("/users/{id}/status")
    public Result<UserVO> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        return Result.ok("账号状态已更新", userService.changeStatus(id, status));
    }

    /** 重置密码 */
    @PutMapping("/users/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody AdminPasswordDTO dto) {
        userService.resetPassword(id, dto.getNewPassword());
        return Result.ok("密码已重置", null);
    }

    /** 平台统计 */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        return Result.ok(statsService.platformStats());
    }

    /** 公告列表：含草稿 */
    @GetMapping("/announcements")
    public Result<List<AnnouncementVO>> announcements() {
        return Result.ok(announcementService.adminList());
    }

    @PostMapping("/announcements")
    public Result<AnnouncementVO> createAnnouncement(@Valid @RequestBody AnnouncementDTO dto) {
        return Result.ok("公告已保存", announcementService.create(dto));
    }

    @PutMapping("/announcements/{id}")
    public Result<AnnouncementVO> updateAnnouncement(@PathVariable Long id,
                                                     @Valid @RequestBody AnnouncementDTO dto) {
        return Result.ok("公告已更新", announcementService.update(id, dto));
    }

    @DeleteMapping("/announcements/{id}")
    public Result<Void> deleteAnnouncement(@PathVariable Long id) {
        announcementService.delete(id);
        return Result.ok("公告已删除", null);
    }
}
