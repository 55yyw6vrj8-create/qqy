package com.todoflow.mapper;
 
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.todoflow.entity.Todo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
 
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
 
/**
 * 待办 Mapper
 * 统计类查询集中在此，避免在 Service 里手拼 SQL 字符串
 */
public interface TodoMapper extends BaseMapper<Todo> {
 
    /**
     * 某用户自 from 起「有完成任务」的日期集合（升序，格式 yyyy-MM-dd）
     * 连续完成天数由 Service 基于该结果回溯计算
     */
    @Select("SELECT DATE_FORMAT(completed_at, '%Y-%m-%d') AS day FROM t_todo " +
            "WHERE user_id = #{userId} AND deleted = 0 AND status = 'DONE' AND completed_at >= #{from} " +
            "GROUP BY DATE_FORMAT(completed_at, '%Y-%m-%d') ORDER BY day")
    List<String> selectDoneDays(@Param("userId") Long userId, @Param("from") LocalDateTime from);
 
    /**
     * 按天统计完成数
     */
    @Select("SELECT DATE_FORMAT(completed_at, '%Y-%m-%d') AS day, COUNT(*) AS total FROM t_todo " +
            "WHERE user_id = #{userId} AND deleted = 0 AND status = 'DONE' AND completed_at >= #{from} " +
            "GROUP BY DATE_FORMAT(completed_at, '%Y-%m-%d') ORDER BY day")
    List<Map<String, Object>> countDoneByDay(@Param("userId") Long userId, @Param("from") LocalDateTime from);
 
    /**
     * 按天统计新建数
     */
    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS day, COUNT(*) AS total FROM t_todo " +
            "WHERE user_id = #{userId} AND deleted = 0 AND created_at >= #{from} " +
            "GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d') ORDER BY day")
    List<Map<String, Object>> countCreatedByDay(@Param("userId") Long userId,
                                                @Param("from") LocalDateTime from);
 
    /**
     * 按分类统计待办总数与未完成数（分类列表页展示用，一次查询避免 N+1）
     */
    @Select("SELECT category_id AS categoryId, COUNT(*) AS total, " +
            "SUM(CASE WHEN status <> 'DONE' THEN 1 ELSE 0 END) AS pending FROM t_todo " +
            "WHERE user_id = #{userId} AND deleted = 0 AND category_id IS NOT NULL GROUP BY category_id")
    List<Map<String, Object>> countByCategory(@Param("userId") Long userId);
 
    /**
     * 全站待办总数（管理员看板）
     */
    @Select("SELECT COUNT(*) FROM t_todo WHERE deleted = 0")
    long countAll();
 
    /**
     * 全站已完成数（管理员看板）
     */
    @Select("SELECT COUNT(*) FROM t_todo WHERE deleted = 0 AND status = 'DONE'")
    long countAllDone();
}
