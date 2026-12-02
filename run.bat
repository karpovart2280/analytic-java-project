@echo off
REM Запуск: run.bat          — JavaFX Dashboard + веб-сайт (localhost:8080)
REM         run.bat web      — только веб-сайт (localhost:8080)
chcp 65001 >nul
set JAVA_TOOL_OPTIONS=-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8
echo Запуск компиляции...
call mvn clean compile
if "%1"=="web" (
  echo Запуск только веб-сайта на http://localhost:8080...
  call mvn exec:java
) else (
  echo Запуск Dashboard + веб-сервер (http://localhost:8080)...
  call mvn javafx:run
)
pause