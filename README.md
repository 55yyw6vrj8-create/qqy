# TodoFlow · 个人待办清单与分类管理平台

> 便签墙（Sticky-note Wall）风格的个人待办管理应用：待办清单、分类管理、数据看板与管理后台一体化，前后端分离实现。

![工作台](截图/界面/图F-2_工作台.png)

## 项目简介

TodoFlow 是一个面向个人使用、同时带管理后台的待办清单系统。用户可以维护自己的待办事项与分类，用状态、优先级、截止时间组织任务，并通过数据看板回顾完成情况；管理员可以管理用户与系统公告。

界面采用「便签墙」设计语言：暖色纸面桌面、胡桃木导轨、五色便签纸与黄铜图钉，一条待办就是一张便签，纸色随状态与优先级变化。

## 功能特性

### 普通用户

- **账号体系**：注册 / 登录 / 退出，JWT 鉴权，密码经 BCrypt 加密存储
- **待办清单**：新增、编辑、删除、完成 / 取消完成；按状态（待办 / 进行中 / 已完成）、优先级（高 / 中 / 低）、分类、关键字与时间范围筛选
- **便签墙视图**：按窗口宽度自适应 4 / 3 / 2 / 1 列，长内容便签自然变高，逾期任务带「逾期」印章
- **分类管理**：自定义名称与颜色、拖拽排序、显示每个分类的待办数与未完成数
- **工作台**：今日待办、逾期任务、完成率等指标与四张纸标签
- **数据看板**：完成趋势、分类占比环形图、优先级分布，图表使用纸质配色
- **个人中心**：昵称、邮箱、头像、修改密码

### 管理员

- **用户管理**：分页查询、启用 / 禁用、重置密码
- **公告管理**：发布、编辑、置顶、草稿与发布状态切换
- **系统统计**：用户数、待办数等全局概览

## 技术栈

| 分层 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.5、MyBatis-Plus 3.5、MySQL 8.0、JWT（jjwt）、Spring Security Crypto（BCrypt）、Lombok |
| 前端 | Vue 3.5、TypeScript 5.6、Vite 6、Element Plus 2.9、Pinia、Vue Router 4、ECharts 5、Axios |
| 运行环境 | JDK 17+、Node.js 18+、MySQL 8.0 |

后端默认端口 `8080`；前端开发端口 `5173`，免安装版本由 `serve.js` 托管在 `5174`，并把 `/api` 代理到 `8080`。

## 快速开始

### 方式一：免安装运行（无需编译）

`运行程序/` 内已包含打包好的后端 jar 与构建好的前端页面，只需三步：

| 步骤 | 操作 | 说明 |
| --- | --- | --- |
| 1 | 双击 `运行程序/1-初始化数据库.cmd` | 创建数据库 `todoflow`、4 张表并写入演示数据，只需执行一次 |
| 2 | 双击 `运行程序/2-启动后端.cmd` | 启动 `todoflow-backend.jar`（端口 8080），看到 `Started TodoFlowApplication` 即成功 |
| 3 | 双击 `运行程序/3-启动前端.cmd` | 启动静态服务并自动打开 <http://localhost:5174> |

> 第 1、3 步分别需要本机有 MySQL 8.0 与 Node.js 18+，且命令在 PATH 中可用。

### 方式二：从源码构建

```bash
# 后端（JDK 17+、Maven）
cd 23060942-覃秋宇-项目源码/backend
mvn clean package -DskipTests
java -jar target/todoflow-backend-1.0.0.jar

# 前端（Node.js 18+）
cd 23060942-覃秋宇-项目源码/frontend
npm install
npm run dev      # 开发模式，http://127.0.0.1:5173
npm run build    # 产物在 dist/，可复制到 运行程序/前端网页
```

数据库连接、JWT 配置位于 `23060942-覃秋宇-项目源码/backend/src/main/resources/application.yml`，默认使用本地 MySQL 的 `todoflow / todoflow123` 账号；建表脚本在该文件同级的 `sql/schema.sql`，应用启动时会自动执行（全部为 `CREATE TABLE IF NOT EXISTS`，可重复运行）。

## 演示账号

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 普通用户 | `demo` | `demo123` |
| 管理员 | `admin` | `admin123` |

## 目录结构

```text
.
├─ 23060942-覃秋宇-项目源码/        完整工程源码
│  ├─ backend/                    Spring Boot 3 后端（Maven 工程）
│  │  └─ src/main/java/com/todoflow/
│  │     ├─ controller/           接口层
│  │     ├─ service/              业务层
│  │     ├─ mapper/               数据访问（MyBatis-Plus）
│  │     ├─ entity/ dto/          实体与传输对象
│  │     ├─ security/             JWT、登录拦截器、角色注解
│  │     └─ config/ common/       配置与统一返回结构
│  ├─ frontend/                   Vue 3 + TypeScript 前端（Vite 工程）
│  │  └─ src/
│  │     ├─ views/                页面（工作台、待办、分类、统计、后台等）
│  │     ├─ layouts/ components/  布局与公共组件
│  │     ├─ api/ stores/ router/  请求封装、状态管理、路由
│  │     └─ styles/               设计变量与全局样式
│  └─ docs/
│     ├─ paper/                   课程论文、用例 / 架构 / ER 图、测试结果
│     ├─ screenshots/             界面截图
│     ├─ sql/                     schema.sql、demo_data.sql
│     └─ package/                 启动脚本
├─ 运行程序/                       免安装可运行版本（jar + 前端静态文件 + 启动脚本）
├─ 截图/                          论文附录使用的界面图与设计图
└─ 23060942-覃秋宇-TodoFlow个人待办清单与分类管理平台.docx   课程设计论文
```

## 数据库设计

| 表名 | 说明 |
| --- | --- |
| `t_user` | 用户：登录名、BCrypt 密码、昵称、邮箱、头像、角色（USER / ADMIN）、状态、逻辑删除 |
| `t_category` | 待办分类：所属用户、名称、色值、排序号、逻辑删除 |
| `t_todo` | 待办事项：所属用户、分类、标题、描述、状态（TODO / DOING / DONE）、优先级（LOW / MEDIUM / HIGH）、截止时间、完成时间、逻辑删除 |
| `t_announcement` | 系统公告：标题、正文、状态（PUBLISHED / DRAFT）、置顶、发布人 |

所有业务表以 `user_id` 做数据隔离，并使用 `deleted` 字段实现逻辑删除。

## 主要接口

| 前缀 | 说明 |
| --- | --- |
| `/api/auth` | 注册、登录、退出、当前用户 |
| `/api/todos` | 待办增删改查、今日待办、状态切换 |
| `/api/categories` | 分类增删改查与排序 |
| `/api/stats` | 概览、完成趋势、分类占比 |
| `/api/announcements` | 公告（公开列表与后台管理） |
| `/api/users` | 个人资料、修改密码 |
| `/api/admin` | 管理员：用户管理、公告管理、系统统计 |

## 界面预览

| 待办清单（便签墙） | 分类管理（分类贴纸） |
| --- | --- |
| ![待办清单](截图/界面/图F-3_待办清单列表.png) | ![分类管理](截图/界面/图F-5_分类管理.png) |

| 数据看板 | 管理后台 |
| --- | --- |
| ![数据看板](截图/界面/图F-6_数据看板.png) | ![管理后台](截图/界面/图F-7_管理后台-用户管理.png) |

## 相关文档

- 课程设计论文：`23060942-覃秋宇-TodoFlow个人待办清单与分类管理平台.docx`（含自动生成的目录与页码，正文重新编页）
- 设计图（用例图、架构图、ER 图）：`截图/设计图/`
- 测试结果：`23060942-覃秋宇-项目源码/docs/paper/test_results.json`

## 说明

- 仓库中的 `application.yml` 使用的是本地演示配置（数据库账号与 JWT 密钥），仅用于课程设计与本地运行，部署到生产环境前应改为通过环境变量注入，并更换 JWT 密钥。
- 本项目为课程设计作品，用于学习与交流。
