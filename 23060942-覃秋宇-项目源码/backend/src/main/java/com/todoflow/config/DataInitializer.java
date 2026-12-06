package com.todoflow.config;

import com.todoflow.entity.Announcement;
import com.todoflow.entity.Category;
import com.todoflow.entity.Todo;
import com.todoflow.entity.User;
import com.todoflow.mapper.AnnouncementMapper;
import com.todoflow.mapper.CategoryMapper;
import com.todoflow.mapper.TodoMapper;
import com.todoflow.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 演示数据初始化：仅在用户表为空时执行一次
 * 首次启动后即可直接登录看到完整界面，无需手工导数据
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;
    private final TodoMapper todoMapper;
    private final AnnouncementMapper announcementMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /** 5 个演示分类：名称与色值 */
    private static final String[][] CATEGORIES = {
            {"工作", "#5B8FF9"},
            {"学习", "#5AD8A6"},
            {"生活", "#F6BD16"},
            {"健康", "#E8684A"},
            {"兴趣", "#9270CA"}
    };

    /** 30 条待办：标题、分类下标、优先级、状态、截止日相对今天的天数 */
    private static final Object[][] TODOS = {
            {"整理本周工作周报", 0, "HIGH", "DONE", -4},
            {"回复客户邮件", 0, "MEDIUM", "DOING", 0},
            {"准备项目评审材料", 0, "HIGH", "DONE", -2},
            {"更新需求文档", 0, "MEDIUM", "TODO", -1},
            {"排查线上告警", 0, "HIGH", "DOING", 0},
            {"编写接口文档", 0, "MEDIUM", "DONE", -5},
            {"复习 Java 并发编程", 1, "HIGH", "DONE", 1},
            {"完成算法题 5 道", 1, "MEDIUM", "DOING", 2},
            {"读完《重构》第三章", 1, "LOW", "DONE", -6},
            {"整理 Spring Boot 笔记", 1, "MEDIUM", "TODO", 0},
            {"复习 MySQL 索引", 1, "HIGH", "DONE", -3},
            {"完成课程作业", 1, "MEDIUM", "TODO", -2},
            {"缴纳水电费", 2, "HIGH", "DONE", -7},
            {"预约体检", 2, "MEDIUM", "TODO", 0},
            {"采购一周食材", 2, "LOW", "DOING", 1},
            {"整理书桌", 2, "LOW", "DONE", -8},
            {"更换客厅灯泡", 2, "LOW", "TODO", -1},
            {"给父母打电话", 2, "MEDIUM", "TODO", 0},
            {"晨跑 5 公里", 3, "HIGH", "DONE", -1},
            {"健身房力量训练", 3, "MEDIUM", "DOING", 1},
            {"早睡打卡", 3, "LOW", "DONE", -2},
            {"体重记录", 3, "LOW", "TODO", 2},
            {"练习吉他 30 分钟", 4, "MEDIUM", "DONE", -3},
            {"拍摄城市夜景", 4, "LOW", "TODO", -3},
            {"写读书笔记", 4, "MEDIUM", "DONE", -4},
            {"整理照片库", 4, "LOW", "TODO", 3},
            {"归档合同扫描件", 0, "LOW", "TODO", 5},
            {"安排下周站会", 0, "MEDIUM", "DONE", -6},
            {"观看 Vue3 进阶视频", 1, "LOW", "TODO", 7},
            {"整理书桌抽屉", 2, "LOW", "TODO", 0}
    };

    /** 已完成待办的完成日相对今天的天数，刻意覆盖最近 7 天以形成连续完成记录 */
    private static final int[] DONE_DAYS = {0, 0, 1, 1, 2, 3, 3, 4, 5, 6, 6, 9, 11};

    @Override
    public void run(ApplicationArguments args) {
        Long userCount = userMapper.selectCount(null);
        if (userCount != null && userCount > 0) {
            log.info("已有 {} 个账号，跳过演示数据初始化", userCount);
            return;
        }

        User demo = createUser("demo", "demo123", "演示同学", "demo@todoflow.dev", "USER", 1);
        User admin = createUser("admin", "admin123", "系统管理员", "admin@todoflow.dev", "ADMIN", 1);
        log.info("演示账号已创建：demo/demo123、admin/admin123");

        LocalDate today = LocalDate.now();
        List<Category> categories = new ArrayList<>();
        for (int i = 0; i < CATEGORIES.length; i++) {
            Category category = new Category();
            category.setUserId(demo.getId());
            category.setName(CATEGORIES[i][0]);
            category.setColor(CATEGORIES[i][1]);
            category.setSortNo(i + 1);
            categoryMapper.insert(category);
            categories.add(category);
        }

        int doneIndex = 0;
        for (int i = 0; i < TODOS.length; i++) {
            Object[] row = TODOS[i];
            Todo todo = new Todo();
            todo.setUserId(demo.getId());
            todo.setCategoryId(categories.get((Integer) row[1]).getId());
            todo.setTitle((String) row[0]);
            todo.setContent(contentOf((String) row[0]));
            todo.setPriority((String) row[2]);
            todo.setStatus((String) row[3]);
            todo.setDueDate(today.plusDays((Integer) row[4]).atTime(18, 0));

            // 创建时间散布在最近两周，让趋势图有起伏
            LocalDateTime createdAt = today.minusDays((i * 5) % 14).atTime(9 + (i % 8), (i * 7) % 60);
            todo.setCreatedAt(createdAt);
            todo.setUpdatedAt(createdAt);

            if ("DONE".equals(row[3]) && doneIndex < DONE_DAYS.length) {
                LocalDateTime completedAt = today.minusDays(DONE_DAYS[doneIndex])
                        .atTime(10 + doneIndex % 9, (doneIndex * 11) % 60);
                todo.setCompletedAt(completedAt);
                doneIndex++;
            }
            todoMapper.insert(todo);
        }
        log.info("演示数据已写入：{} 个分类、{} 条待办", categories.size(), TODOS.length);

        createAnnouncement(admin.getId(), "TodoFlow 1.0 正式发布",
                "待办清单、分类管理、数据看板与管理员后台全部上线，欢迎体验。", "PUBLISHED", 1, today.minusDays(9));
        createAnnouncement(admin.getId(), "期末答辩安排与材料提交说明",
                "请各班同学于本周五前完成系统演示录像，并按学号顺序提交源码与论文。", "PUBLISHED", 0, today.minusDays(4));
        createAnnouncement(admin.getId(), "数据备份策略调整（草稿）",
                "计划将数据库备份频率由每周调整为每日，待运维确认后发布。", "DRAFT", 0, today.minusDays(2));
    }

    private User createUser(String username, String rawPassword, String nickname,
                            String email, String role, int status) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode(rawPassword));
        user.setNickname(nickname);
        user.setEmail(email);
        user.setRole(role);
        user.setStatus(status);
        userMapper.insert(user);
        return user;
    }

    private void createAnnouncement(Long createdBy, String title, String content,
                                    String status, int top, LocalDate day) {
        Announcement announcement = new Announcement();
        announcement.setTitle(title);
        announcement.setContent(content);
        announcement.setStatus(status);
        announcement.setTop(top);
        announcement.setCreatedBy(createdBy);
        LocalDateTime createdAt = day.atTime(10, 30);
        announcement.setCreatedAt(createdAt);
        announcement.setUpdatedAt(createdAt);
        announcementMapper.insert(announcement);
    }

    private String contentOf(String title) {
        return title + "：按计划推进，完成后在系统中勾选状态即可。";
    }
}
