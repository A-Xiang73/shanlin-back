@echo off
chcp 65001 >nul
setlocal

title 山林土鸡蛋管理系统 - 一键停止

echo ========================================================
echo          山林土鸡蛋管理系统 - 一键停止脚本
echo ========================================================
echo.

powershell -NoProfile -Command "foreach ($port in @(8080, 80)) { $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue; if ($conns) { $procIds = $conns | Select-Object -ExpandProperty OwningProcess -Unique; foreach ($procId in $procIds) { try { Stop-Process -Id $procId -Force -ErrorAction Stop; Write-Host ('[已停止] 端口 ' + $port + ' 进程 PID=' + $procId) } catch { Write-Host ('[警告] 停止端口 ' + $port + ' 进程 PID=' + $procId + ' 失败: ' + $_.Exception.Message) } } } else { Write-Host ('[跳过] 端口 ' + $port + ' 当前未运行') } }"

echo.
echo 所有服务已处理完成。
pause
endlocal
