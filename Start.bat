@echo off
setlocal
cd /d "%~dp0"
java -jar ChudoObuv.jar
if errorlevel 1 pause
