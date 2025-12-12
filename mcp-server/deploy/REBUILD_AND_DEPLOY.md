# Пересборка и развертывание обновленного JAR

## Проблема

В логах VPS не видно параметров модели, что означает, что установлена старая версия JAR файла без оптимизаций.

## Решение: Пересборка и развертывание

### Шаг 1: Пересборка JAR на локальной машине

```bash
cd mcp-server
./gradlew shadowChatApiJar
```

JAR файл будет создан в: `build/libs/chat-api.jar`

### Шаг 2: Копирование нового JAR на VPS

```bash
scp build/libs/chat-api.jar root@46.17.40.87:/opt/chat-api/chat-api.jar
```

### Шаг 3: Перезапуск сервиса на VPS

```bash
ssh root@46.17.40.87
sudo systemctl restart chat-api
sudo systemctl status chat-api
```

### Шаг 4: Проверка логов

```bash
sudo journalctl -u chat-api -n 50 --no-pager
```

Теперь должны быть видны параметры модели:
```
Параметры модели:
  Temperature: 0.3
  Max Tokens: 2048
  Context Window: 4096
  Top P: 0.8
  Top K: 30
  Repeat Penalty: 1.15
```

## Автоматический скрипт

Создайте скрипт для автоматизации:

```bash
#!/bin/bash
cd mcp-server
./gradlew shadowChatApiJar
scp build/libs/chat-api.jar root@46.17.40.87:/opt/chat-api/chat-api.jar
ssh root@46.17.40.87 "sudo systemctl restart chat-api && sudo systemctl status chat-api --no-pager -l | head -30"
```
