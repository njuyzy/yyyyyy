@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"

where pwsh >nul 2>nul
if %errorlevel%==0 (
  pwsh -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\demo\Start-FullDemo.ps1" %*
) else (
  powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\demo\Start-FullDemo.ps1" %*
)
set "DEMO_EXIT_CODE=%errorlevel%"

echo.
if not "%DEMO_EXIT_CODE%"=="0" (
  echo 全流程演示数据准备失败，请查看上方错误信息。
) else (
  echo 全流程演示数据准备完成。
)
pause
endlocal & exit /b %DEMO_EXIT_CODE%
