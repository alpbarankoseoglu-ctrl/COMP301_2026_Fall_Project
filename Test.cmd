@echo off
cd /d "%~dp0"
echo Run Start.cmd first. This test adds demo records.
docker build --target verify --progress=plain -t current-verify .
if errorlevel 1 goto failed
docker run --rm --network current-ev_default -e BASE_URL=http://web:80 -v "%cd%\scripts:/tests:ro" python:3.12-alpine python -u /tests/workflow.py
if errorlevel 1 goto failed
echo All checks passed.
pause
exit /b 0
:failed
echo A check failed. See output above.
pause
exit /b 1
