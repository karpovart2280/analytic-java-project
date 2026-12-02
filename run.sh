#!/bin/sh
# Запуск: ./run.sh          — JavaFX Dashboard + веб-сайт (localhost:8080)
#         ./run.sh web      — только веб-сайт (localhost:8080)

export PATH="/opt/homebrew/bin:$PATH"

export JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"

echo "Запуск компиляции..."
mvn clean compile

if [ "$1" = "web" ]; then
  echo "Запуск только веб-сайта на http://localhost:8080..."
  mvn exec:java
else
  echo "Запуск Dashboard + веб-сервер (http://localhost:8080)..."
  mvn javafx:run
fi

read -p "Нажмите Enter для выхода..."