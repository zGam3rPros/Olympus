@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0verify-installation.ps1"
exit /b %ERRORLEVEL%
