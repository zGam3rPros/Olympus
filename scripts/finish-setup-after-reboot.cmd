@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0finish-setup-after-reboot.ps1"
exit /b %ERRORLEVEL%
