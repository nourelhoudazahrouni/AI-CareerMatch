@echo off
REM Lance le service IA (FastAPI, port 8000)
title IA CareerMatch - port 8000
cd /d "%~dp0"
set "PY=C:\Users\Mega-Pc\AppData\Local\Microsoft\WindowsApps\python3.13.exe"
if not exist "%PY%" set "PY=%LOCALAPPDATA%\Microsoft\WindowsApps\python3.13.exe"
if not exist "%PY%" set "PY=python"
echo Python utilise : %PY%
"%PY%" -m pip install -q -r ai-service\requirements.txt
"%PY%" ai-service\main.py
pause
