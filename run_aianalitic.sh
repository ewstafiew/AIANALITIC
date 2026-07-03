#!/bin/bash

# Скрипт для запуска AIANALITIC с рабочего стола macOS

# Определяем директорию, где находится скрипт
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "🚀 Запуск AIANALITIC..."
echo "📁 Директория: $SCRIPT_DIR"

# Проверяем наличие Java
if ! command -v java &> /dev/null; then
    echo "❌ Java не установлена!"
    echo "Установите Java 25 или выше:"
    echo "1. Посетите https://adoptium.net/"
    echo "2. Скачайте и установите Temurin 25"
    exit 1
fi

# Проверяем версию Java
JAVA_VERSION_RAW=$(java -version 2>&1 | head -n 1)
JAVA_VERSION=$(echo "$JAVA_VERSION_RAW" | sed 's/.*"\([0-9]*\)".*/\1/')
if [ -z "$JAVA_VERSION" ]; then
    JAVA_VERSION=$(echo "$JAVA_VERSION_RAW" | grep -oE '[0-9]+' | head -1)
fi
if [ "$JAVA_VERSION" -lt 21 ]; then
    echo "⚠️  Требуется Java 21 или выше (установлена: $JAVA_VERSION)"
    echo "Обновите Java: https://adoptium.net/"
fi

# Запускаем приложение
echo "✅ Java $JAVA_VERSION обнаружена"
echo "📊 Запуск AIANALITIC..."

# Запускаем через Gradle (для разработки)
if [ -f "./gradlew" ]; then
    echo "🔧 Запуск через Gradle..."
    ./gradlew run
else
    # Или запускаем собранный JAR
    if [ -f "build/libs/AIANALITIC-1.0-SNAPSHOT.jar" ]; then
        echo "📦 Запуск из JAR файла..."
        java -jar build/libs/AIANALITIC-1.0-SNAPSHOT.jar
    else
        echo "❌ Файлы приложения не найдены!"
        echo "Соберите приложение: ./gradlew build"
        exit 1
    fi
fi
