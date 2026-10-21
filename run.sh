#!/bin/sh

export PATH="/opt/homebrew/bin:$PATH"

export JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"

echo "Запуск компиляции..."
mvn clean compile

echo "Запуск приложения..."
mvn javafx:run

read -p "Нажмите Enter для выхода..."