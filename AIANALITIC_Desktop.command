#!/bin/bash

# 🚀 AIANALITIC — Быстрый запуск с рабочего стола
# Просто скопируйте этот файл на рабочий стол и запускайте двойным кликом!

PROJECT_DIR="/Users/evstafevigoraleksandrovic/IdeaProjects/AIANALITIC"
JAR_FILE="$PROJECT_DIR/build/libs/AIANALITIC-1.0-SNAPSHOT.jar"

# Проверяем Java
if ! command -v java &> /dev/null; then
    osascript -e 'display dialog "❌ Java не установлена!\n\nУстановите Java 21+ с https://adoptium.net/" buttons {"OK"} default button "OK" with icon stop'
    exit 1
fi

# Если JAR нет — собираем
if [ ! -f "$JAR_FILE" ]; then
    osascript -e 'display dialog "🔧 Собираю проект... Это займёт несколько секунд." buttons {"OK"} default button "OK" with icon note'
    cd "$PROJECT_DIR" && ./gradlew build -q
    if [ $? -ne 0 ]; then
        osascript -e 'display dialog "❌ Ошибка сборки проекта!" buttons {"OK"} default button "OK" with icon stop'
        exit 1
    fi
fi

# Запускаем приложение (без окна терминала)
cd "$PROJECT_DIR"
java -jar "$JAR_FILE" &
