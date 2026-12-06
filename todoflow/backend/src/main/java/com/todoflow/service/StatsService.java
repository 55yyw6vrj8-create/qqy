package com.todoflow.service;
 
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.todoflow.common.UserContext;
import com.todoflow.entity.Category;
import com.todoflow.entity.Todo;
import com.todoflow.entity.User;
import com.todoflow.mapper.CategoryMapper;
import com.todoflow.mapper.TodoMapper;
import com.todoflow.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
 
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
 
/**
 * 统计服务：工作台概览、趋势、分类分布、平台统计
 * 其中「连续完成天数」是整个系统的巧思点，算法见 currentStreak 注释
 */
@Service
@RequiredArgsConstructor
public class StatsService {
 
    private final TodoMapper todoMapper;
    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
 
    /**
     * 工作台概览
     */
    public Map<String, Object> overview() {
        Long userId = UserContext.getUserId();
        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        LocalDateTime startOfTomorrow = startOfToday.plusDays(1);
 
        long total = count(userId, null);
        long pending = count(userId, "TODO");
        long doing = count(userId, "DOING");
        long done = count(userId, "DONE");
 
        long doneToday = todoMapper.selectCount(Wrappers.<Todo>lambdaQuery()
                .eq(Todo::getUserId, userId)
                .eq(Todo::getStatus, "DONE")
                .ge(Todo::getCompletedAt, startOfToday)
                .lt(Todo::getCompletedAt, startOfTomorrow));
 
        long overdue = todoMapper.selectCount(Wrappers.<Todo>lambdaQuery()
                .eq(Todo::getUserId, userId)
                .ne(Todo::getStatus, "DONE")
                .isNotNull(Todo::getDueDate)
                .lt(Todo::getDueDate, LocalDateTime.now()));
 
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("pending", pending);
        result.put("doing", doing);
        result.put("done", done);
        result.put("doneToday", doneToday);
        result.put("overdue", overdue);
        // 完成率：已完成 / 总数，保留一位小数
        result.put("rate", total == 0 ? 0.0 : Math.round(done * 1000.0 / total) / 10.0);
        result.put("streak", currentStreak(userId));
        return result;
    }
 
    /**
     * 近 days 天的完成与新建趋势，缺失的日期补 0
     */
    public List<Map<String, Object>> trend(int days) {
        int span = Math.min(Math.max(days, 1), 30);
        Long userId = UserContext.getUserId();
        LocalDate from = LocalDate.now().minusDays(span - 1L);
 
        Map<String, Long> doneMap = toDayMap(todoMapper.countDoneByDay(userId, from.atStartOfDay()));
        Map<String, Long> createdMap = toDayMap(todoMapper.countCreatedByDay(userId, from.atStartOfDay()));
 
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int i = 0; i < span; i++) {
            LocalDate day = from.plusDays(i);
            String key = day.toString();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("day", key);
            row.put("done", doneMap.getOrDefault(key, 0L));
            row.put("created", createdMap.getOrDefault(key, 0L));
            rows.add(row);
        }
        return rows;
    }
 
    /**
     * 分类分布（含「未分类」桶），用于饼图
     */
    public List<Map<String, Object>> categoryStat() {
        Long userId = UserContext.getUserId();
        Map<Long, Category> categories = categoryMapper.selectList(
                        Wrappers.<Category>lambdaQuery().eq(Category::getUserId, userId))
                .stream().collect(Collectors.toMap(Category::getId, Function.identity()));
 
        List<Map<String, Object>> rows = new ArrayList<>();
        long classified = 0;
        for (Map<String, Object> row : todoMapper.countByCategory(userId)) {
            Long cid = row.get("categoryId") instanceof Number n ? n.longValue() : null;
            long total = row.get("total") instanceof Number n ? n.longValue() : 0;
            Category category = cid == null ? null : categories.get(cid);
            if (category == null) {
                continue;
            }
            classified += total;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", category.getName());
            item.put("color", category.getColor());
            item.put("value", total);
            rows.add(item);
        }
 
        long all = count(userId, null);
        long uncategorized = all - classified;
        if (uncategorized > 0) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", "未分类");
            item.put("color", "#C9CDD4");
            item.put("value", uncategorized);
            rows.add(item);
        }
        rows.sort((a, b) -> Long.compare((Long) b.get("value"), (Long) a.get("value")));
        return rows;
    }
 
    /**
     * 平台统计（仅管理员）
     */
    public Map<String, Object> platformStats() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userCount", userMapper.selectCount(Wrappers.<User>lambdaQuery()));
        result.put("todoCount", todoMapper.countAll());
        result.put("doneCount", todoMapper.countAllDone());
        result.put("categoryCount", categoryMapper.selectCount(Wrappers.<Category>lambdaQuery()));
        return result;
    }
 
    /**
     * 连续完成天数
     * 规则：今天有完成记录就从今天往前数；今天还没有则从昨天往前数（保住"连胜未断"的体验）；
     * 超过 60 天无完成即视为断档。
     */
    private int currentStreak(Long userId) {
        LocalDate today = LocalDate.now();
        List<String> days = todoMapper.selectDoneDays(userId, today.minusDays(60).atStartOfDay());
        if (days == null || days.isEmpty()) {
            return 0;
        }
        Set<LocalDate> set = new HashSet<>();
        for (String d : days) {
            set.add(LocalDate.parse(d));
        }
        LocalDate cursor = today;
        if (!set.contains(cursor)) {
            cursor = cursor.minusDays(1);
            if (!set.contains(cursor)) {
                return 0;
            }
        }
        int streak = 0;
        while (set.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }
 
    private long count(Long userId, String status) {
        var wrapper = Wrappers.<Todo>lambdaQuery().eq(Todo::getUserId, userId);
        if (status != null) {
            wrapper.eq(Todo::getStatus, status);
        }
        Long c = todoMapper.selectCount(wrapper);
        return c == null ? 0 : c;
    }
 
    private Map<String, Long> toDayMap(List<Map<String, Object>> rows) {
        Map<String, Long> map = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object day = row.get("day");
            Object total = row.get("total");
            if (day == null) {
                continue;
            }
            map.put(String.valueOf(day), total instanceof Number n ? n.longValue() : 0L);
        }
        return map;
    }
}
