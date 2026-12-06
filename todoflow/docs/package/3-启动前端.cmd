@echo off
chcp 65001 >nul
title TodoFlow - 第 3 步：启动前端页面

echo ============================================================
echo   TodoFlow 个人待办清单与分类管理平台
echo   第 3 步：启动前端页面（端口 5174）
echo ============================================================
echo.

where node >nul 2>nul
if errorlevel 1 (
  echo [错误] 未找到 node 命令。
  echo        请先安装 Node.js 18 或更高版本（官网 LTS 版即可）。
  echo.
  pause
  exit /b 1
)

if not exist "serve.js" (
  echo [错误] 同目录下未找到 serve.js
  pause
  exit /b 1
)

if not exist "前端网页\index.html" (
  echo [错误] 未找到「前端网页」目录，请确认压缩包已完整解压。
  pause
  exit /b 1
)

echo [提示] 请先确认第 2 步的后端窗口仍在运行（端口 8080）。
echo [启动中] 启动后浏览器会自动打开 http://localhost:5174
echo.

start "" http://localhost:5174
node serve.js 5174

echo.
echo [已停止] 前端服务已退出。
pause
