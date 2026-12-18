@echo off
setlocal
cd /d "%~dp0"
chcp 65001 >nul
java -Dfile.encoding=UTF-8 -cp ChudoObuv.jar com.example.obuv.db.CheckDatabase
pause
