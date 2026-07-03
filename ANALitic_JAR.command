#!/bin/bash

# Запуск ANALitic через JAR файл (быстро, без Gradle)

PROJECT_DIR="/Users/evstafevigoraleksandrovic/IdeaProjects/ANALitic"
JAR_FILE="$PROJECT_DIR/build/libs/ANALitic-1.0-SNAPSHOT.jar"

echo "🚀 Запуск ANALitic через JAR..."
echo "📁 Директория: $PROJECT_DIR"
echo "📦 JAR файл: $JAR_FILE"

# Проверяем Java
if ! command -v java &> /dev/null; then
    echo "❌ Java не установлена!"
    echo "Установите Java 25 или выше: https://adoptium.net/"
    exit 1
fi

# Проверяем JAR файл
if [ ! -f "$JAR_FILE" ]; then
    echo "❌ JAR файл не найден!"
    echo "Соберите приложение: ./gradlew build"
    exit 1
fi

# Проверяем версию Java
JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
echo "✅ Java $JAVA_VERSION обнаружена"

# Запускаем приложение
echo "🎯 Запуск приложения..."
echo "========================================"
java -jar "$JAR_FILE"

# Если приложение завершилось
echo ""
echo "========================================"
echo "Приложение завершено."
read -p "Нажмите Enter для выхода..."