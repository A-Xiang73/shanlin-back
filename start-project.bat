@echo off
setlocal

set "PROJECT_ROOT=%~dp0"
set "BACKEND_JAR=%PROJECT_ROOT%ruoyi-admin\target\ruoyi-admin.jar"
set "FRONTEND_DIR=%PROJECT_ROOT%ruoyi-ui"

if not exist "%BACKEND_JAR%" (
    echo [ERROR] Backend jar not found: %BACKEND_JAR%
    pause
    exit /b 1
)

if not exist "%FRONTEND_DIR%\node_modules" (
    echo [ERROR] Frontend dependencies not found. Run npm install in ruoyi-ui first.
    pause
    exit /b 1
)

echo Starting backend on http://localhost:8080 ...
start "shanlin-backend" cmd /k "cd /d ""%PROJECT_ROOT%"" && java -jar ""%BACKEND_JAR%"""

echo Starting frontend on http://localhost ...
start "shanlin-frontend" cmd /k "cd /d ""%FRONTEND_DIR%"" && npm run dev"

echo.
echo Startup commands sent.
echo Frontend: http://localhost/
echo Backend:  http://localhost:8080/
echo Keep the two command windows open while using the application.
endlocal
