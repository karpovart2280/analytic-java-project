@echo off
chcp 65001 >nul
set JAVA_TOOL_OPTIONS=-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8

echo Остановка старых процессов на порту 8080...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :8080 ^| findstr LISTENING') do (
    echo Убиваем PID %%a
    taskkill /PID %%a /F >nul 2>&1
)

echo Запуск приложения...
mvn clean compile
mvn javafx:run
pause