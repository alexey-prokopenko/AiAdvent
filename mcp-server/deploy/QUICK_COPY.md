# Быстрое копирование chat-api.service на VPS

## Правильная команда для вашего VPS

### Вариант 1: Если используете стандартный порт SSH (22)

```bash
scp mcp-server/deploy/chat-api.service root@46.17.40.87:/tmp/chat-api.service
```

Или если используете другого пользователя:
```bash
scp mcp-server/deploy/chat-api.service user@46.17.40.87:/tmp/chat-api.service
```

### Вариант 2: Если используете нестандартный порт SSH

```bash
scp -P 2222 mcp-server/deploy/chat-api.service root@46.17.40.87:/tmp/chat-api.service
```

(Замените 2222 на ваш порт SSH)

## После копирования выполните на VPS:

```bash
# Подключитесь к VPS
ssh root@46.17.40.87

# Скопируйте файл в нужное место
sudo cp /tmp/chat-api.service /etc/systemd/system/chat-api.service

# Перезагрузите systemd
sudo systemctl daemon-reload

# Перезапустите сервис
sudo systemctl restart chat-api

# Проверьте статус
sudo systemctl status chat-api
```

## Или используйте автоматический скрипт:

```bash
cd mcp-server/deploy
./copy-to-vps.sh root@46.17.40.87
```

## Важно:

- **Не используйте** `http://` в команде scp
- **Не используйте** порт 8080 (это порт вашего приложения, не SSH)
- SSH использует порт **22** по умолчанию (или другой, если настроен)
- Обязательно укажите **пользователя** перед IP (root@ или user@)
