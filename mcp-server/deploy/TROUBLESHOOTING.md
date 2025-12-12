# Диагностика проблемы "timeout"

## Шаг 1: Проверка статуса сервиса на VPS

```bash
ssh root@46.17.40.87
sudo systemctl status chat-api
```

### Что проверить:
- ✅ Сервис должен быть в статусе `active (running)`
- ❌ Если `inactive` или `failed` - сервис не запущен

## Шаг 2: Проверка логов

```bash
sudo journalctl -u chat-api -n 100 --no-pager
```

### Что искать:
- Ошибки запуска
- Проблемы с подключением к Ollama
- Ошибки Java
- Параметры модели (должны быть видны при запуске)

## Шаг 3: Проверка доступности Ollama

```bash
# Проверка, что Ollama запущен
sudo systemctl status ollama

# Проверка доступности Ollama API
curl http://localhost:11434/api/tags
```

## Шаг 4: Проверка порта 8080

```bash
# Проверка, что порт слушается
sudo netstat -tlnp | grep 8080
# или
sudo ss -tlnp | grep 8080

# Проверка извне (с вашей машины)
curl http://46.17.40.87:8080/v1/health
```

## Шаг 5: Проверка firewall

```bash
# Проверка правил firewall
sudo ufw status
# или
sudo iptables -L -n | grep 8080
```

Если порт закрыт, откройте его:
```bash
sudo ufw allow 8080/tcp
sudo ufw reload
```

## Шаг 6: Проверка таймаутов в приложении

Если сервис работает, но все равно timeout, возможно проблема в таймаутах клиента.

### Проверка в Android приложении:
- Увеличьте таймаут запросов
- Проверьте URL подключения

## Быстрое решение проблем

### Проблема: Сервис не запущен

```bash
ssh root@46.17.40.87
sudo systemctl start chat-api
sudo systemctl enable chat-api
sudo systemctl status chat-api
```

### Проблема: Ollama не запущен

```bash
sudo systemctl start ollama
sudo systemctl enable ollama
```

### Проблема: Порт закрыт

```bash
sudo ufw allow 8080/tcp
sudo ufw reload
```

### Проблема: Сервис падает при запуске

Проверьте логи:
```bash
sudo journalctl -u chat-api -n 200 --no-pager
```

Возможные причины:
- JAR файл не найден: проверьте путь `/opt/chat-api/chat-api.jar`
- Java не установлена: `java -version`
- Недостаточно памяти: проверьте `-Xmx512m` в service файле

## Полная диагностика одной командой

```bash
ssh root@46.17.40.87 << 'ENDSSH'
echo "=== Статус chat-api ==="
sudo systemctl status chat-api --no-pager -l | head -20

echo ""
echo "=== Статус ollama ==="
sudo systemctl status ollama --no-pager -l | head -10

echo ""
echo "=== Последние логи chat-api ==="
sudo journalctl -u chat-api -n 30 --no-pager

echo ""
echo "=== Проверка порта 8080 ==="
sudo netstat -tlnp | grep 8080 || echo "Порт 8080 не слушается"

echo ""
echo "=== Проверка Ollama API ==="
curl -s http://localhost:11434/api/tags | head -5 || echo "Ollama недоступен"
ENDSSH
```
