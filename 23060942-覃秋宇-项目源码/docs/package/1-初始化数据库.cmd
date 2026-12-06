@echo off
chcp 65001 >nul
title TodoFlow - 第 1 步：初始化数据库

echo ============================================================
echo   TodoFlow 个人待办清单与分类管理平台
echo   第 1 步：初始化数据库（MySQL 8）
echo ============================================================
echo.
echo 前提：本机已安装 MySQL 8，且 mysql 命令已加入 PATH。
echo 本脚本会依次执行：
echo   1) 创建数据库 todoflow（utf8mb4）
echo   2) 建立 4 张数据表（schema.sql）
echo   3) 写入演示数据（demo_data.sql）
echo.
echo 注意：demo_data.sql 只在首次初始化时执行，重复执行会产生重复数据。
echo.

where mysql >nul 2>nul
if errorlevel 1 (
  echo [错误] 未找到 mysql 命令。
  echo        请安装 MySQL 8 后，把 MySQL 的 bin 目录加入系统 PATH 再重试。
  echo.
  pause
  exit /b 1
)

set /p DBPASS=请输入 MySQL root 密码（直接回车表示空密码）：

echo.
echo [1/3] 创建数据库 todoflow ...
mysql -u root -p%DBPASS% -e "CREATE DATABASE IF NOT EXISTS todoflow DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
if errorlevel 1 goto FAILED

echo [2/3] 创建数据表 ...
mysql -u root -p%DBPASS% --default-character-set=utf8mb4 todoflow < schema.sql
if errorlevel 1 goto FAILED

echo [3/3] 写入演示数据 ...
mysql -u root -p%DBPASS% --default-character-set=utf8mb4 todoflow < demo_data.sql
if errorlevel 1 goto FAILED

echo.
echo [完成] 数据库初始化成功。
echo        演示账号：demo / demo123（普通用户）、admin / admin123（管理员）
echo.
pause
exit /b 0

:FAILED
echo.
echo [失败] 数据库初始化未完成，请检查上面的报错信息。
echo        常见原因：MySQL 服务未启动、密码错误、端口被占用。
echo.
pause
exit /b 1
