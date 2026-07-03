# Установка AIANALITIC на рабочий стол macOS

## Способ 1: Самый простой и быстрый (рекомендуется) 🏆

На рабочем столе уже есть файл **`AIANALITIC_Desktop.command`**.

1. **Просто дважды кликните** на `AIANALITIC_Desktop.command` на рабочем столе
2. Приложение запустится **мгновенно** (без ожидания Gradle)
3. При первом запуске macOS может спросить разрешение — нажмите **"Открыть"**

**Как это работает:**
- Запускает уже собранный JAR-файл напрямую через `java -jar`
- Если JAR не найден — автоматически собирает проект через Gradle
- Не открывает окно терминала — приложение работает в фоне
- При ошибках показывает понятные диалоговые окна macOS

**Если нужно обновить JAR после изменений в коде:**
```bash
cd ~/IdeaProjects/AIANALITIC && ./gradlew build
```
Или просто удалите JAR-файл — скрипт сам пересоберёт его при следующем запуске.

---

## Способ 2: Быстрый запуск через Gradle

1. **Скопируйте файл `AIANALITIC.command` на рабочий стол:**
   ```bash
   cp /Users/evstafevigoraleksandrovic/IdeaProjects/AIANALITIC/AIANALITIC.command ~/Desktop/
   ```

2. **Сделайте файл исполняемым (если нужно):**
   ```bash
   chmod +x ~/Desktop/AIANALITIC.command
   ```

3. **Запустите приложение:**
   - Дважды кликните на `AIANALITIC.command` на рабочем столе
   - При первом запуске macOS может спросить разрешение - нажмите "Открыть"
   - **Внимание:** этот способ запускает Gradle, что может занять 5-10 секунд

---

## Способ 3: Создание ярлыка приложения

1. **Создайте папку для приложения на рабочем столе:**
   ```bash
   mkdir -p ~/Desktop/AIANALITIC.app/Contents/MacOS
   ```

2. **Создайте скрипт запуска:**
   ```bash
   cat > ~/Desktop/AIANALITIC.app/Contents/MacOS/AIANALITIC << 'EOF'
   #!/bin/bash
   cd "/Users/evstafevigoraleksandrovic/IdeaProjects/AIANALITIC"
   ./gradlew run
   EOF
   
   chmod +x ~/Desktop/AIANALITIC.app/Contents/MacOS/AIANALITIC
   ```

3. **Создайте файл Info.plist:**
   ```bash
   cat > ~/Desktop/AIANALITIC.app/Contents/Info.plist << 'EOF'
   <?xml version="1.0" encoding="UTF-8"?>
   <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
   <plist version="1.0">
   <dict>
       <key>CFBundleExecutable</key>
       <string>AIANALITIC</string>
       <key>CFBundleIdentifier</key>
       <string>com.aianalitic.app</string>
       <key>CFBundleName</key>
       <string>AIANALITIC</string>
       <key>CFBundleVersion</key>
       <string>1.0</string>
       <key>CFBundleShortVersionString</key>
       <string>1.0</string>
       <key>NSHighResolutionCapable</key>
       <true/>
   </dict>
   </plist>
   EOF
   ```

---

## Способ 4: Использование дистрибутива

1. **Найдите собранный дистрибутив:**
   ```bash
   ls build/distributions/
   # AIANALITIC-1.0-SNAPSHOT.zip
   ```

2. **Распакуйте на рабочий стол:**
   ```bash
   unzip build/distributions/AIANALITIC-1.0-SNAPSHOT.zip -d ~/Desktop/
   ```

3. **Запустите приложение:**
   ```bash
   cd ~/Desktop/AIANALITIC-1.0-SNAPSHOT
   ./bin/AIANALITIC
   ```

---

## Способ 5: Создание службы запуска (для частого использования)

1. **Создайте службу LaunchAgent:**
   ```bash
   cat > ~/Library/LaunchAgents/com.aianalitic.plist << 'EOF'
   <?xml version="1.0" encoding="UTF-8"?>
   <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
   <plist version="1.0">
   <dict>
       <key>Label</key>
       <string>com.aianalitic</string>
       <key>ProgramArguments</key>
       <array>
           <string>/bin/bash</string>
           <string>-c</string>
           <string>cd "/Users/evstafevigoraleksandrovic/IdeaProjects/AIANALITIC" && ./gradlew run</string>
       </array>
       <key>RunAtLoad</key>
       <false/>
       <key>KeepAlive</key>
       <false/>
   </dict>
   </plist>
   EOF
   ```

2. **Добавьте в Dock:**
   - Перетащите `AIANALITIC.command` в панель Dock
   - Или создайте ярлык через Automator

---

## Устранение проблем

### Проблема: "Невозможно открыть приложение"
**Решение:** 
1. Откройте Системные настройки → Защита и безопасность → Основные
2. Нажмите "Открыть" рядом с сообщением о заблокированном приложении

### Проблема: "Java не найдена"
**Решение:**
```bash
# Установите Java 21+
brew install --cask temurin
```

### Проблема: "Permission denied"
**Решение:**
```bash
chmod +x ~/Desktop/AIANALITIC.command
chmod +x ~/Desktop/AIANALITIC_Desktop.command
```

---

## Быстрые команды

```bash
# Копирование на рабочий стол
cp AIANALITIC.command ~/Desktop/
cp AIANALITIC_Desktop.command ~/Desktop/

# Запуск с рабочего стола
open ~/Desktop/AIANALITIC_Desktop.command

# Создание ярлыка в Dock (после первого запуска)
# 1. Запустите приложение
# 2. В Dock нажмите ПКМ на иконку Terminal
# 3. Выберите "Параметры" → "Оставить в Dock"
```

---

## Примечания

- Приложение требует **Java 21** или выше
- Для работы с DeepSeek API нужен интернет
- API ключ можно ввести прямо в интерфейсе приложения
- Все данные хранятся только в памяти и удаляются после закрытия
