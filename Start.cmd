@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\Start.ps1"
if errorlevel 1 echo Startup did not finish. See the error and README.md.
pause
