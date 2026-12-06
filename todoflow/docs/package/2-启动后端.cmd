@echo off
chcp 65001 >nul
title TodoFlow - 第 2 步：启动后端服务

echo ============================================================
echo   TodoFlow 个人待办清单与分类管理平台
echo   第 2 步：启动后端（Spring Boot，端口 8080）
echo ============================================================
echo.

where java >nul 2>nul
if errorlevel 1 (
  echo [错误] 未找到 java 命令。
  echo        请先安装 JDK 17 或更高版本，并把 bin 目录加入 PATH。
  echo.
  pause
  exit /b 1
)

echo [信息] 当前 Java 版本：
java -version 2>&1 | findstr /i "version"
echo.

if not exist "todoflow-backend.jar" (
  echo [错误] 同目录下未找到 todoflow-backend.jar
  pause
  exit /b 1
)

set DBUSER=todoflow
set DBPASS=todoflow123
set /p INUSER=数据库用户名（默认 todoflow，直接回车即可）：
if not "%INUSER%"=="" set DBUSER=%INUSER%
set /p INPASS=数据库密码（默认 todoflow123，直接回车即可）：
if not "%INPASS%"=="" set DBPASS=%INPASS%

echo.
echo [提示] 如数据库账号是 root，用户名请填 root，密码填你的 root 密码。
echo [启动中] 首次启动约需 10-20 秒，出现 Started TodoFlowApplication 即成功。
echo          启动后请保持本窗口打开，关闭窗口即停止服务。
echo.

java -jar todoflow-backend.jar --spring.datasource.username=%DBUSER% --spring.datasource.password=%DBPASS%

echo.
echo [已停止] 后端服务已退出。
pause
