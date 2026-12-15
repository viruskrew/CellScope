@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Build.ps1"
if errorlevel 1 (
  echo Build failed.
  if not "%1"=="--quiet" pause
  exit /b 1
)
echo APK ready: "%~dp0CellScope.apk"
if not "%1"=="--quiet" pause

