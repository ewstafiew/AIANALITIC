#!/bin/bash

# Прямой запуск AIANALITIC без Gradle (чтобы избежать проблем с прогресс-баром)
# Использует собранный JAR файл для более надёжного запуска

PROJECT_DIR="/Users/evstafevigoraleksandrovic/IdeaProjects/AIANALITIC"
cd "$PROJECT_DIR"

echo "🚀 Прямой запуск AIANALITIC..."
echo "📁 Директория: $PROJECT_DIR"

# Проверяем Java
if ! command -v java &> /dev/null; then
    echo "❌ Java не установлена!"
    echo "Установите Java 21 или выше: https://adoptium.net/"
    exit 1
fi

# Проверяем наличие JAR файла, если нет — собираем
JAR_FILE="$PROJECT_DIR/build/libs/AIANALITIC-1.0-SNAPSHOT.jar"
if [ ! -f "$JAR_FILE" ]; then
    echo "🔧 JAR файл не найден. Собираем проект через Gradle..."
    ./gradlew build
    if [ $? -ne 0 ]; then
        echo "❌ Ошибка сборки проекта!"
        exit 1
    fi
fi

# Запускаем через JAR
echo "📦 Запуск из JAR файла..."
java -jar "$JAR_FILE"
