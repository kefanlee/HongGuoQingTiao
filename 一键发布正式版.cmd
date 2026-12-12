@echo off
setlocal
set "PSModulePath=%SystemRoot%\System32\WindowsPowerShell\v1.0\Modules"
powershell.exe -NoLogo -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0scripts\publish-release.ps1"
if errorlevel 1 (
    pause
    exit /b 1
)
timeout /t 12 >nul 2>nul
exit /b 0
