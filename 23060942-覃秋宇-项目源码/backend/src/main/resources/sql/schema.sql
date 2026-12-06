-- ============================================================
-- TodoFlow 建表脚本（MySQL 8.0）
-- 全部使用 CREATE TABLE IF NOT EXISTS，应用每次启动可重复执行
-- ============================================================

CREATE TABLE IF NOT EXISTS t_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(32)  NOT NULL COMMENT '登录名，全局唯一',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 散列后的密码',
    nickname    VARCHAR(32)  DEFAULT NULL COMMENT '昵称',
    email       VARCHAR(64)  DEFAULT NULL COMMENT '邮箱',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    role        VARCHAR(16)  NOT NULL DEFAULT 'USER' COMMENT 'USER 普通用户 / ADMIN 管理员',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 正常 / 0 禁用',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    created_at  DATETIME     DEFAULT NULL COMMENT '创建时间',
    updated_at  DATETIME     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户表';

CREATE TABLE IF NOT EXISTS t_category (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT      NOT NULL COMMENT '所属用户',
    name        VARCHAR(32) NOT NULL COMMENT '分类名称',
    color       VARCHAR(16) NOT NULL DEFAULT '#5B8FF9' COMMENT '分类色值',
    sort_no     INT         NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    created_at  DATETIME    DEFAULT NULL COMMENT '创建时间',
    updated_at  DATETIME    DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_category_user (user_id),
    KEY idx_category_user_sort (user_id, sort_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '待办分类表';

CREATE TABLE IF NOT EXISTS t_todo (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id      BIGINT       NOT NULL COMMENT '所属用户，数据级隔离的键',
    category_id  BIGINT       DEFAULT NULL COMMENT '所属分类，可为空',
    title        VARCHAR(100) NOT NULL COMMENT '待办标题',
    content      TEXT         DEFAULT NULL COMMENT '详细描述',
    status       VARCHAR(16)  NOT NULL DEFAULT 'TODO' COMMENT 'TODO / DOING / DONE',
    priority     VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM' COMMENT 'LOW / MEDIUM / HIGH',
    due_date     DATETIME     DEFAULT NULL COMMENT '截止时间',
    completed_at DATETIME     DEFAULT NULL COMMENT '完成时间，统计与连续天数依赖该字段',
    deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    created_at   DATETIME     DEFAULT NULL COMMENT '创建时间',
    updated_at   DATETIME     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_todo_user_status (user_id, status),
    KEY idx_todo_user_completed (user_id, completed_at),
    KEY idx_todo_user_created (user_id, created_at),
    KEY idx_todo_category (category_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '待办事项表';

CREATE TABLE IF NOT EXISTS t_announcement (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title       VARCHAR(100) NOT NULL COMMENT '公告标题',
    content     TEXT         DEFAULT NULL COMMENT '公告正文',
    status      VARCHAR(16)  NOT NULL DEFAULT 'PUBLISHED' COMMENT 'PUBLISHED 已发布 / DRAFT 草稿',
    top         TINYINT      NOT NULL DEFAULT 0 COMMENT '1 置顶 / 0 普通',
    created_by  BIGINT       DEFAULT NULL COMMENT '发布人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    created_at  DATETIME     DEFAULT NULL COMMENT '创建时间',
    updated_at  DATETIME     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_announcement_status (status, top)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统公告表';
