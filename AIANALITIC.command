#!/bin/bash

# AIANALITIC Launcher for macOS Desktop
# Этот файл можно запускать двойным кликом с рабочего стола

# Путь к исходной директории проекта
PROJECT_DIR="/Users/evstafevigoraleksandrovic/IdeaProjects/AIANALITIC"

# Проверяем существование директории
if [ ! -d "$PROJECT_DIR" ]; then
    osascript <<EOF
    tell application "Terminal"
        activate
        do script "echo '❌ Ошибка: Директория проекта не найдена!' && echo 'Исходная директория: $PROJECT_DIR' && echo 'Пожалуйста, убедитесь что проект AIANALITIC существует' && sleep 5"
    end tell
EOF
    exit 1
fi

# Открываем новое окно Terminal с приложением
osascript <<EOF
tell application "Terminal"
    activate
    do script "cd \"$PROJECT_DIR\" && echo '🚀 Запуск AIANALITIC...' && echo '📁 Директория: $PROJECT_DIR' && ./run_aianalitic.sh"
end tell
EOF
