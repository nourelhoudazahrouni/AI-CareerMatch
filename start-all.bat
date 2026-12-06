@echo off
REM Demarre tout le projet AI CareerMatch en un double-clic.
REM Prerequis : MySQL demarre dans XAMPP.
cd /d "%~dp0"
echo Arret des anciennes instances (ports 8081 et 8000)...
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":8081 " ^| findstr LISTENING') do taskkill /F /PID %%p >nul 2>&1
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":8000 " ^| findstr LISTENING') do taskkill /F /PID %%p >nul 2>&1
REM Laisse a Windows le temps de liberer les ports
ping -n 4 127.0.0.1 >nul
echo Demarrage du service IA...
start "IA CareerMatch" cmd /k "%~dp0start-ai.bat"
echo Demarrage de Spring Boot (compilation complete : ~1 min)...
start "Spring Boot CareerMatch" cmd /k "%~dp0start-backend.bat"
ping -n 60 127.0.0.1 >nul
start "" http://localhost:8081
