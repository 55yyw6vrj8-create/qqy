package com.todoflow.service;
 
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.todoflow.common.BusinessException;
import com.todoflow.common.UserContext;
import com.todoflow.dto.CategoryDTO;
import com.todoflow.dto.CategoryVO;
import com.todoflow.entity.Category;
import com.todoflow.entity.Todo;
import com.todoflow.mapper.CategoryMapper;
import com.todoflow.mapper.TodoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
 
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
 
/**
 * 分类服务：增删改查 + 删除前引用校验
 */
@Service
@RequiredArgsConstructor
public class CategoryService {
 
    private final CategoryMapper categoryMapper;
    private final TodoMapper todoMapper;
 
    public List<CategoryVO> list() {
        Long userId = UserContext.getUserId();
        List<Category> list = categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                .eq(Category::getUserId, userId)
                .orderByAsc(Category::getSortNo)
                .orderByAsc(Category::getId));
 
        // 一次聚合出每个分类的待办数量，避免逐个 count 造成 N+1
        Map<Long, int[]> stats = new HashMap<>();
        for (Map<String, Object> row : todoMapper.countByCategory(userId)) {
            Long cid = toLong(row.get("categoryId"));
            int total = toInt(row.get("total"));
            int pending = toInt(row.get("pending"));
            if (cid != null) {
                stats.put(cid, new int[]{total, pending});
            }
        }
 
        return list.stream().map(c -> {
            CategoryVO vo = CategoryVO.from(c);
            int[] s = stats.get(c.getId());
            if (s != null) {
                vo.setTodoCount(s[0]);
                vo.setPendingCount(s[1]);
            }
            return vo;
        }).collect(Collectors.toList());
    }
 
    public CategoryVO create(CategoryDTO dto) {
        Long userId = UserContext.getUserId();
        assertNameAvailable(userId, dto.getName(), null);
        Category category = new Category();
        category.setUserId(userId);
        category.setName(dto.getName().trim());
        category.setColor(dto.getColor() == null || dto.getColor().isBlank() ? "#5B8FF9" : dto.getColor());
        category.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        categoryMapper.insert(category);
        return CategoryVO.from(categoryMapper.selectById(category.getId()));
    }
 
    public CategoryVO update(Long id, CategoryDTO dto) {
        Category category = getOwned(id);
        assertNameAvailable(category.getUserId(), dto.getName(), id);
        category.setName(dto.getName().trim());
        if (dto.getColor() != null && !dto.getColor().isBlank()) {
            category.setColor(dto.getColor());
        }
        if (dto.getSortNo() != null) {
            category.setSortNo(dto.getSortNo());
        }
        categoryMapper.updateById(category);
        return CategoryVO.from(categoryMapper.selectById(id));
    }
 
    /**
     * 删除分类：仍有未完成待办时拒绝；只剩已完成待办时允许删除，并把它们的分类置空
     */
    @Transactional
    public void delete(Long id) {
        Category category = getOwned(id);
        Long pending = todoMapper.selectCount(Wrappers.<Todo>lambdaQuery()
                .eq(Todo::getUserId, category.getUserId())
                .eq(Todo::getCategoryId, id)
                .ne(Todo::getStatus, "DONE"));
        if (pending != null && pending > 0) {
            throw new BusinessException(400,
                    "该分类下还有 " + pending + " 条未完成待办，请先移出或完成后再删除");
        }
        todoMapper.update(null, Wrappers.<Todo>lambdaUpdate()
                .eq(Todo::getUserId, category.getUserId())
                .eq(Todo::getCategoryId, id)
                .set(Todo::getCategoryId, null));
        categoryMapper.deleteById(id);
    }
 
    private Category getOwned(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(404, "分类不存在");
        }
        if (!category.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(403, "无权操作他人的分类");
        }
        return category;
    }
 
    private void assertNameAvailable(Long userId, String name, Long excludeId) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(400, "分类名称不能为空");
        }
        var wrapper = Wrappers.<Category>lambdaQuery()
                .eq(Category::getUserId, userId)
                .eq(Category::getName, name.trim());
        if (excludeId != null) {
            wrapper.ne(Category::getId, excludeId);
        }
        Long count = categoryMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BusinessException("已存在同名分类");
        }
    }
 
    private static Long toLong(Object v) {
        return v instanceof Number n ? n.longValue() : null;
    }
 
    private static int toInt(Object v) {
        return v instanceof Number n ? n.intValue() : 0;
    }
}
