package com.todoflow.controller;
 
import com.todoflow.common.PageResult;
import com.todoflow.common.Result;
import com.todoflow.dto.TodoDTO;
import com.todoflow.dto.TodoQueryDTO;
import com.todoflow.dto.TodoVO;
import com.todoflow.service.TodoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
 
import java.util.List;
 
/**
 * 待办接口（核心业务模块）
 */
@RestController
@RequestMapping("/api/todos")
@RequiredArgsConstructor
public class TodoController {
 
    private final TodoService todoService;
 
    /** 条件分页查询 */
    @GetMapping
    public Result<PageResult<TodoVO>> page(TodoQueryDTO query) {
        return Result.ok(todoService.page(query));
    }
 
    /** 今日待办（未完成且截止在明天之前） */
    @GetMapping("/today")
    public Result<List<TodoVO>> today() {
        return Result.ok(todoService.today());
    }
 
    @GetMapping("/{id}")
    public Result<TodoVO> detail(@PathVariable Long id) {
        return Result.ok(todoService.detail(id));
    }
 
    @PostMapping
    public Result<TodoVO> create(@Valid @RequestBody TodoDTO dto) {
        return Result.ok("待办创建成功", todoService.create(dto));
    }
 
    @PutMapping("/{id}")
    public Result<TodoVO> update(@PathVariable Long id, @Valid @RequestBody TodoDTO dto) {
        return Result.ok("待办更新成功", todoService.update(id, dto));
    }
 
    /** 变更状态：TODO / DOING / DONE */
    @PatchMapping("/{id}/status")
    public Result<TodoVO> changeStatus(@PathVariable Long id, @RequestParam String status) {
        return Result.ok("状态已更新", todoService.changeStatus(id, status));
    }
 
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        todoService.delete(id);
        return Result.ok("待办已删除", null);
    }
}
