package com.todoflow.service;
 
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.todoflow.common.BusinessException;
import com.todoflow.common.PageResult;
import com.todoflow.common.UserContext;
import com.todoflow.dto.TodoDTO;
import com.todoflow.dto.TodoQueryDTO;
import com.todoflow.dto.TodoVO;
import com.todoflow.entity.Category;
import com.todoflow.entity.Todo;
import com.todoflow.mapper.CategoryMapper;
import com.todoflow.mapper.TodoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
 
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
 
/**
 * 待办服务：增删改查、条件分页、状态流转
 */
@Service
@RequiredArgsConstructor
public class TodoService {
 
    private static final Set<String> STATUS = Set.of("TODO", "DOING", "DONE");
    private static final Set<String> PRIORITY = Set.of("LOW", "MEDIUM", "HIGH");
 
    private final TodoMapper todoMapper;
    private final CategoryMapper categoryMapper;
 
    /**
     * 条件分页查询：只查当前用户的数据（数据级权限）
     */
    public PageResult<TodoVO> page(TodoQueryDTO q) {
        LambdaQueryWrapper<Todo> wrapper = Wrappers.<Todo>lambdaQuery()
                .eq(Todo::getUserId, UserContext.getUserId());
 
        if (q.getStatus() != null && !q.getStatus().isBlank()) {
            wrapper.eq(Todo::getStatus, q.getStatus());
        }
        if (q.getPriority() != null && !q.getPriority().isBlank()) {
            wrapper.eq(Todo::getPriority, q.getPriority());
        }
        if (q.getCategoryId() != null) {
            wrapper.eq(Todo::getCategoryId, q.getCategoryId());
        }
        if (q.getKeyword() != null && !q.getKeyword().isBlank()) {
            String kw = q.getKeyword().trim();
            wrapper.and(w -> w.like(Todo::getTitle, kw).or().like(Todo::getContent, kw));
        }
 
        // 只开放两个排序字段，避免把优先级按字母序排（HIGH < LOW < MEDIUM 无业务含义）
        SFunction<Todo, LocalDateTime> sortColumn = "dueDate".equals(q.getSortBy())
                ? Todo::getDueDate
                : Todo::getCreatedAt;
        wrapper.orderBy(true, q.isAsc(), sortColumn);
 
        Page<Todo> page = todoMapper.selectPage(new Page<>(q.getPage(), q.getSize()), wrapper);
        return new PageResult<>(toVOList(page.getRecords()), page.getTotal(),
                page.getCurrent(), page.getSize());
    }
 
    public TodoVO detail(Long id) {
        return toVO(getOwned(id), categoryMap());
    }
 
    /**
     * 今日视图：未完成且截止时间早于明天（含已逾期的）
     */
    public List<TodoVO> today() {
        LocalDateTime end = LocalDate.now().plusDays(1).atStartOfDay();
        List<Todo> list = todoMapper.selectList(Wrappers.<Todo>lambdaQuery()
                .eq(Todo::getUserId, UserContext.getUserId())
                .ne(Todo::getStatus, "DONE")
                .lt(Todo::getDueDate, end)
                .orderByAsc(Todo::getDueDate));
        return toVOList(list);
    }
 
    public TodoVO create(TodoDTO dto) {
        Long userId = UserContext.getUserId();
        assertCategoryOwned(dto.getCategoryId(), userId);
 
        Todo todo = new Todo();
        todo.setUserId(userId);
        todo.setCategoryId(dto.getCategoryId());
        todo.setTitle(dto.getTitle().trim());
        todo.setContent(dto.getContent());
        todo.setStatus(normalizeStatus(dto.getStatus(), "TODO"));
        todo.setPriority(normalizePriority(dto.getPriority()));
        todo.setDueDate(dto.getDueDate());
        if ("DONE".equals(todo.getStatus())) {
            todo.setCompletedAt(LocalDateTime.now());
        }
        todoMapper.insert(todo);
        return toVO(todoMapper.selectById(todo.getId()), categoryMap());
    }
 
    public TodoVO update(Long id, TodoDTO dto) {
        Todo todo = getOwned(id);
        assertCategoryOwned(dto.getCategoryId(), todo.getUserId());
 
        todo.setCategoryId(dto.getCategoryId());
        todo.setTitle(dto.getTitle().trim());
        todo.setContent(dto.getContent());
        todo.setPriority(normalizePriority(dto.getPriority()));
        todo.setDueDate(dto.getDueDate());
        if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
            applyStatus(todo, dto.getStatus());
        }
        todoMapper.updateById(todo);
        return toVO(todoMapper.selectById(id), categoryMap());
    }
 
    /**
     * 状态流转：置为 DONE 时写入 completedAt，从 DONE 改回其它状态时清空
     */
    @Transactional
    public TodoVO changeStatus(Long id, String status) {
        Todo todo = getOwned(id);
        applyStatus(todo, status);
        todoMapper.updateById(todo);
        return toVO(todoMapper.selectById(id), categoryMap());
    }
 
    public void delete(Long id) {
        getOwned(id);
        todoMapper.deleteById(id);
    }
 
    // ---------------- 内部工具 ----------------
 
    private void applyStatus(Todo todo, String status) {
        String normalized = normalizeStatus(status, "TODO");
        boolean wasDone = "DONE".equals(todo.getStatus());
        todo.setStatus(normalized);
        if ("DONE".equals(normalized)) {
            if (!wasDone || todo.getCompletedAt() == null) {
                todo.setCompletedAt(LocalDateTime.now());
            }
        } else {
            todo.setCompletedAt(null);
        }
    }
 
    private String normalizeStatus(String status, String fallback) {
        if (status == null || status.isBlank()) {
            return fallback;
        }
        String upper = status.toUpperCase();
        if (!STATUS.contains(upper)) {
            throw new BusinessException(400, "状态值不合法，只能是 TODO / DOING / DONE");
        }
        return upper;
    }
 
    private String normalizePriority(String priority) {
        if (priority == null || priority.isBlank()) {
            return "MEDIUM";
        }
        String upper = priority.toUpperCase();
        if (!PRIORITY.contains(upper)) {
            throw new BusinessException(400, "优先级不合法，只能是 LOW / MEDIUM / HIGH");
        }
        return upper;
    }
 
    private void assertCategoryOwned(Long categoryId, Long userId) {
        if (categoryId == null) {
            return;
        }
        Category category = categoryMapper.selectById(categoryId);
        if (category == null || !category.getUserId().equals(userId)) {
            throw new BusinessException(400, "分类不存在或不属于当前用户");
        }
    }
 
    private Todo getOwned(Long id) {
        Todo todo = todoMapper.selectById(id);
        if (todo == null) {
            throw new BusinessException(404, "待办不存在");
        }
        if (!todo.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(403, "无权操作他人的待办");
        }
        return todo;
    }
 
    private Map<Long, Category> categoryMap() {
        return categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                        .eq(Category::getUserId, UserContext.getUserId()))
                .stream().collect(Collectors.toMap(Category::getId, Function.identity()));
    }
 
    private List<TodoVO> toVOList(List<Todo> list) {
        Map<Long, Category> map = categoryMap();
        return list.stream().map(t -> toVO(t, map)).collect(Collectors.toList());
    }
 
    private TodoVO toVO(Todo todo, Map<Long, Category> map) {
        TodoVO vo = new TodoVO();
        vo.setId(todo.getId());
        vo.setCategoryId(todo.getCategoryId());
        vo.setTitle(todo.getTitle());
        vo.setContent(todo.getContent());
        vo.setStatus(todo.getStatus());
        vo.setPriority(todo.getPriority());
        vo.setDueDate(todo.getDueDate());
        vo.setCompletedAt(todo.getCompletedAt());
        vo.setCreatedAt(todo.getCreatedAt());
        vo.setUpdatedAt(todo.getUpdatedAt());
        vo.setOverdue(todo.getDueDate() != null
                && !"DONE".equals(todo.getStatus())
                && todo.getDueDate().isBefore(LocalDateTime.now()));
        if (todo.getCategoryId() != null) {
            Category category = map.get(todo.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
                vo.setCategoryColor(category.getColor());
            }
        }
        return vo;
    }
}
