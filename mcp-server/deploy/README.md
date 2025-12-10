# Развертывание Chat API сервера на VPS

Этот документ описывает процесс развертывания Chat API сервера с локальной LLM на VPS.

## Требования

- VPS с Debian 11 (или совместимой системой)
- Минимум 2GB RAM
- Минимум 5GB свободного места на диске
- Root доступ

## Шаг 1: Подготовка VPS

Подключитесь к VPS по SSH:

```bash
ssh root@46.17.40.87
```

## Шаг 2: Установка Ollama и зависимостей

Выполните скрипт установки:

```bash
chmod +x setup-vps.sh
sudo ./setup-vps.sh
```

Скрипт выполнит:
- Обновление системы
- Установку Java 11
- Установку Ollama
- Загрузку модели TinyLlama
- Настройку firewall

## Шаг 3: Сборка приложения

На вашей локальной машине соберите JAR файл:

```bash
cd mcp-server
./gradlew build
```

Создайте JAR с зависимостями (fat JAR):

```bash
./gradlew shadowJar
```

Или используйте стандартную задачу:

```bash
./gradlew installDist
```

JAR файл будет находиться в `build/libs/` или `build/install/`.

## Шаг 4: Копирование файлов на VPS

Скопируйте JAR файл на VPS:

```bash
scp build/libs/mcp-server-1.0.0.jar root@46.17.40.87:/opt/chat-api/chat-api.jar
```

Скопируйте systemd service файл:

```bash
scp deploy/chat-api.service root@46.17.40.87:/etc/systemd/system/
```

## Шаг 5: Настройка и запуск сервиса

На VPS выполните:

```bash
# Перезагрузка systemd
sudo systemctl daemon-reload

# Включение автозапуска
sudo systemctl enable chat-api

# Запуск сервиса
sudo systemctl start chat-api

# Проверка статуса
sudo systemctl status chat-api

# Просмотр логов
sudo journalctl -u chat-api -f
```

## Шаг 6: Проверка работы

Проверьте health endpoint:

```bash
curl http://localhost:8080/v1/health
```

Должен вернуться JSON с статусом "ok".

## Настройка переменных окружения

Вы можете настроить сервис, отредактировав `/etc/systemd/system/chat-api.service`:

```ini
Environment="OLLAMA_URL=http://localhost:11434"
Environment="PORT=8080"
Environment="MODEL_NAME=tinyllama"
Environment="HOST=0.0.0.0"
```

После изменения выполните:

```bash
sudo systemctl daemon-reload
sudo systemctl restart chat-api
```

## Управление сервисом

```bash
# Запуск
sudo systemctl start chat-api

# Остановка
sudo systemctl stop chat-api

# Перезапуск
sudo systemctl restart chat-api

# Статус
sudo systemctl status chat-api

# Логи
sudo journalctl -u chat-api -f
```

## Устранение неполадок

### Сервис не запускается

Проверьте логи:

```bash
sudo journalctl -u chat-api -n 50
```

### Ollama не доступен

Проверьте статус Ollama:

```bash
sudo systemctl status ollama
```

Проверьте, что модель загружена:

```bash
ollama list
```

Если модель отсутствует, загрузите её:

```bash
ollama pull tinyllama
```

### Порт занят

Проверьте, что порт 8080 свободен:

```bash
sudo netstat -tulpn | grep 8080
```

Или измените порт в systemd service файле.

## Безопасность

Для production окружения рекомендуется:

1. Настроить HTTPS через reverse proxy (nginx)
2. Добавить аутентификацию в API
3. Настроить firewall для ограничения доступа
4. Использовать отдельного пользователя вместо root

## Обновление приложения

Для обновления приложения:

```bash
# Остановите сервис
sudo systemctl stop chat-api

# Скопируйте новый JAR
scp build/libs/mcp-server-1.0.0.jar root@46.17.40.87:/opt/chat-api/chat-api.jar

# Запустите сервис
sudo systemctl start chat-api
```
