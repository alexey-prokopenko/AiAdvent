# Инструкция по копированию chat-api.service на VPS

## Способ 1: Копирование через SCP (рекомендуется)

### Если у вас есть SSH доступ к VPS:

```bash
# Замените user@your-vps на ваши данные
scp mcp-server/deploy/chat-api.service user@your-vps:/tmp/chat-api.service

# Затем на VPS выполните:
ssh user@your-vps
sudo cp /tmp/chat-api.service /etc/systemd/system/chat-api.service
sudo systemctl daemon-reload
sudo systemctl restart chat-api
```

### Пример с конкретными данными:

```bash
# Если ваш VPS: root@192.168.1.100
scp mcp-server/deploy/chat-api.service root@192.168.1.100:/tmp/chat-api.service

# Или если используете другой пользователь:
scp mcp-server/deploy/chat-api.service user@example.com:/tmp/chat-api.service
```

## Способ 2: Ручное копирование через редактор

### На VPS выполните:

```bash
# Создайте/отредактируйте файл
sudo nano /etc/systemd/system/chat-api.service
```

### Скопируйте следующее содержимое:

```ini
[Unit]
Description=Chat API Server with Local LLM
After=network.target ollama.service
Requires=ollama.service

[Service]
Type=simple
User=root
WorkingDirectory=/opt/chat-api
ExecStart=/usr/bin/java -Xmx512m -Xms256m -jar /opt/chat-api/chat-api.jar
Restart=always
RestartSec=10
StandardOutput=journal
StandardError=journal

# Переменные окружения
Environment="OLLAMA_URL=http://localhost:11434"
Environment="PORT=8080"
Environment="MODEL_NAME=tinyllama"
Environment="HOST=0.0.0.0"

# Оптимизированные параметры модели для повышения точности ответов
# Temperature: 0.3 - низкая для детерминированных, точных ответов
# Max Tokens: 2048 - достаточно для структурированных ответов
# Context Window: 4096 - стандартное окно контекста
# Top P: 0.8 - умеренное разнообразие
# Top K: 30 - ограниченный словарь для точности
# Repeat Penalty: 1.15 - избегаем повторений
Environment="TEMPERATURE=0.3"
Environment="MAX_TOKENS=2048"
Environment="CONTEXT_WINDOW=4096"
Environment="TOP_P=0.8"
Environment="TOP_K=30"
Environment="REPEAT_PENALTY=1.15"

[Install]
WantedBy=multi-user.target
```

### Сохраните файл (Ctrl+O, Enter, Ctrl+X в nano)

## Способ 3: Через wget/curl (если файл доступен по HTTP)

Если вы загрузили файл на GitHub или другой сервис:

```bash
# На VPS:
sudo wget https://your-url/chat-api.service -O /etc/systemd/system/chat-api.service
# или
sudo curl https://your-url/chat-api.service -o /etc/systemd/system/chat-api.service
```

## После копирования файла

### 1. Перезагрузите systemd:

```bash
sudo systemctl daemon-reload
```

### 2. Перезапустите сервис:

```bash
sudo systemctl restart chat-api
```

### 3. Проверьте статус:

```bash
sudo systemctl status chat-api
```

### 4. Проверьте логи (должны быть видны параметры модели):

```bash
sudo journalctl -u chat-api -f
```

В логах должны быть видны:
```
Параметры модели:
  Temperature: 0.3
  Max Tokens: 2048
  Context Window: 4096
  Top P: 0.8
  Top K: 30
  Repeat Penalty: 1.15
```

## Проверка применения изменений

### Проверка через API:

```bash
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "tinyllama",
    "messages": [
      {"role": "user", "content": "Тест оптимизации"}
    ]
  }'
```

## Если что-то пошло не так

### Откат к предыдущей версии:

```bash
# Создайте backup перед изменениями (рекомендуется)
sudo cp /etc/systemd/system/chat-api.service /etc/systemd/system/chat-api.service.backup

# Если нужно откатиться:
sudo cp /etc/systemd/system/chat-api.service.backup /etc/systemd/system/chat-api.service
sudo systemctl daemon-reload
sudo systemctl restart chat-api
```

### Просмотр текущей конфигурации:

```bash
sudo cat /etc/systemd/system/chat-api.service
```
