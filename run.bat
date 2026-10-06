@echo off
chcp 65001 >nul
set JAVA_TOOL_OPTIONS=-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8
echo Запуск компиляции...
call mvn clean compile
echo Запуск приложения...
call mvn javafx:run
pause