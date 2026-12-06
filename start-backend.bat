@echo off
REM Compile et lance le backend Spring Boot (port 8081)
title Spring Boot CareerMatch - port 8081
cd /d "%~dp0backend"
call mvnw.cmd clean spring-boot:run
pause
