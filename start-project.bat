@echo off
chcp 65001 >nul
setlocal DisableDelayedExpansion

title 山林土鸡蛋管理系统 - 一键启动

set "PROJECT_ROOT=%~dp0"
if "%PROJECT_ROOT:~-1%"=="\" set "PROJECT_ROOT=%PROJECT_ROOT:~0,-1%"
set "BACKEND_JAR=%PROJECT_ROOT%\ruoyi-admin\target\ruoyi-admin.jar"
set "FRONTEND_DIR=%PROJECT_ROOT%\ruoyi-ui"
set "JAVA_OPTS=-Xms256m -Xmx1024m -XX:MetaspaceSize=128m -XX:MaxMetaspaceSize=512m"

echo ========================================================
echo          山林土鸡蛋管理系统 - 一键启动脚本
echo ========================================================
echo.

:: 1. 检查运行环境
where java >nul 2>&1
if errorlevel 1 (
    echo [错误] 未检测到 java，请先安装 JDK 并配置环境变量。
    pause
    exit /b 1
)

where npm >nul 2>&1
if errorlevel 1 (
    echo [错误] 未检测到 npm，请先安装 Node.js 并配置环境变量。
    pause
    exit /b 1
)

:: 2. 检查 MySQL (3306)
powershell -NoProfile -Command "if (Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue) { exit 0 } else { exit 1 }"
if errorlevel 1 (
    echo [提示] 本地 MySQL（3306）未运行，正在尝试启动服务 MySQL80 ...
    net start MySQL80 >nul 2>&1
    powershell -NoProfile -Command "if (Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue) { exit 0 } else { exit 1 }"
    if errorlevel 1 (
        echo [警告] 未能自动启动 MySQL80，请手动启动 MySQL 或以管理员身份运行本脚本。
    ) else (
        echo [成功] MySQL80 已启动。
    )
) else (
    echo [正常] 本地 MySQL（3306）运行中。
)

:: 3. 检查后端 jar 包（缺失时尝试自动打包）
if not exist "%BACKEND_JAR%" (
    echo [提示] 未找到后端包: %BACKEND_JAR%
    where mvn >nul 2>&1
    if errorlevel 1 (
        echo [错误] 未检测到 mvn，无法自动打包，请先执行打包生成 ruoyi-admin.jar。
        pause
        exit /b 1
    )
    echo [打包] 正在执行 mvn clean package -DskipTests ...
    pushd "%PROJECT_ROOT%" || goto :fail
    call mvn.cmd clean package -DskipTests
    if errorlevel 1 (
        popd
        echo [错误] 后端打包失败，请检查 Maven 输出。
        goto :fail
    )
    popd
    if not exist "%BACKEND_JAR%" (
        echo [错误] 后端打包失败，请检查 Maven 输出。
        pause
        exit /b 1
    )
)

:: 4. 检查前端依赖
if not exist "%FRONTEND_DIR%\node_modules\.bin\vue-cli-service.cmd" (
    echo [提示] 未检测到前端依赖，正在执行 npm install ...
    pushd "%FRONTEND_DIR%" || goto :fail
    call npm.cmd install
    if errorlevel 1 (
        popd
        echo [错误] 前端依赖安装失败，请检查 npm 输出。
        goto :fail
    )
    popd
)

:: 5. 启动后端 (8080)
powershell -NoProfile -Command "if (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue) { exit 0 } else { exit 1 }"
if errorlevel 1 (
    echo [启动] 正在启动后端服务：http://localhost:8080
    rem START can preserve the prior ERRORLEVEL on success.
    ver >nul
    start "shanlin-backend" /d "%PROJECT_ROOT%" "%ComSpec%" /d /k java %JAVA_OPTS% -jar ruoyi-admin\target\ruoyi-admin.jar
    if errorlevel 1 goto :fail
) else (
    echo [跳过] 后端端口 8080 已有监听，未重复启动。
)

:: 6. 启动前端 (80) - 附带 Node 17+/22 OpenSSL 兼容参数
powershell -NoProfile -Command "if (Get-NetTCPConnection -LocalPort 80 -State Listen -ErrorAction SilentlyContinue) { exit 0 } else { exit 1 }"
if errorlevel 1 (
    echo [启动] 正在启动前端服务：http://localhost:80
    rem Keep the OpenSSL flag out of npm on Node versions that do not support it.
    node --openssl-legacy-provider --version >nul 2>&1
    if not errorlevel 1 set "NODE_OPTIONS=%NODE_OPTIONS% --openssl-legacy-provider"
    rem START can preserve the prior ERRORLEVEL on success.
    ver >nul
    start "shanlin-frontend" /d "%FRONTEND_DIR%" "%ComSpec%" /d /k npm.cmd run dev -- --port 80
    if errorlevel 1 goto :fail
) else (
    echo [跳过] 前端端口 80 已有监听，未重复启动。
)

:: 7. 等待前后端就绪
echo.
echo [等待] 正在等待后端（8080）与前端（80）启动完成...
rem The frontend starts listening before webpack finishes its first compilation.
powershell -NoProfile -Command "$deadline = [DateTime]::UtcNow.AddSeconds(90); do { try { $backend = Invoke-WebRequest -UseBasicParsing -Uri 'http://127.0.0.1:8080/' -TimeoutSec 2; $frontend = Invoke-WebRequest -UseBasicParsing -Uri 'http://127.0.0.1/' -TimeoutSec 2; if ($backend.StatusCode -eq 200 -and $frontend.StatusCode -eq 200) { exit 0 } } catch {}; Start-Sleep -Seconds 1 } while ([DateTime]::UtcNow -lt $deadline); exit 1"
if errorlevel 1 goto :not_ready
echo.

echo ========================================================
echo [就绪] 前后端服务均已启动成功！
echo   前端地址: http://localhost/
echo   后端地址: http://localhost:8080/
echo   使用期间请勿关闭 shanlin-backend 和 shanlin-frontend 窗口。
echo ========================================================

echo.
pause
exit /b 0

:not_ready
echo [错误] 等待启动超时，请查看前后端窗口日志。若前端仍在编译，请稍后访问 http://localhost/。
:fail
echo.
pause
exit /b 1
