# Применение оптимизации LLM на VPS

## Быстрое применение оптимизации

### Шаг 1: Обновление модели с квантованием (опционально)

Если хотите использовать квантованную модель для лучшей производительности:

```bash
# На VPS выполните:
cd /opt/chat-api
sudo bash deploy/setup-optimized-model.sh tinyllama q4_k_m
```

Или обновите `MODEL_NAME` в service файле:
```ini
Environment="MODEL_NAME=tinyllama:q4_k_m"
```

### Шаг 2: Обновление конфигурации сервиса

Скопируйте обновленный `chat-api.service` на VPS:

```bash
# На вашей машине:
scp mcp-server/deploy/chat-api.service user@vps:/tmp/

# На VPS:
sudo cp /tmp/chat-api.service /etc/systemd/system/chat-api.service
```

### Шаг 3: Применение изменений

```bash
# Перезагрузите systemd
sudo systemctl daemon-reload

# Перезапустите сервис
sudo systemctl restart chat-api

# Проверьте статус
sudo systemctl status chat-api

# Проверьте логи (должны быть видны параметры модели)
sudo journalctl -u chat-api -f
```

### Шаг 4: Проверка параметров

В логах при запуске должны быть видны:

```
Параметры модели:
  Temperature: 0.3
  Max Tokens: 2048
  Context Window: 4096
  Top P: 0.8
  Top K: 30
  Repeat Penalty: 1.15
```

## Текущая оптимизированная конфигурация

### Параметры модели (для технической поддержки)

- **Temperature: 0.3** - низкая для детерминированных, точных ответов
- **Max Tokens: 2048** - достаточно для структурированных ответов
- **Context Window: 4096** - стандартное окно контекста
- **Top P: 0.8** - умеренное разнообразие
- **Top K: 30** - ограниченный словарь для точности
- **Repeat Penalty: 1.15** - избегаем повторений

### Квантование модели

Рекомендуется использовать `q4_k_m` для оптимального баланса качества и производительности:
- Меньше использование памяти
- Быстрее генерация ответов
- Минимальная потеря качества

## Альтернативные конфигурации

### Для управления задачами (анализ)

```ini
Environment="TEMPERATURE=0.5"
Environment="MAX_TOKENS=3072"
Environment="CONTEXT_WINDOW=8192"
Environment="TOP_P=0.85"
Environment="TOP_K=35"
Environment="REPEAT_PENALTY=1.2"
```

### Для общего чата

```ini
Environment="TEMPERATURE=0.7"
Environment="MAX_TOKENS=2048"
Environment="CONTEXT_WINDOW=4096"
Environment="TOP_P=0.9"
Environment="TOP_K=40"
Environment="REPEAT_PENALTY=1.1"
```

## Улучшения prompt-шаблонов

### ProductSupportService
- ✅ Структурированный промпт с четкими приоритетами источников
- ✅ Правила точности и формата ответов
- ✅ Инструкции по использованию документации и CRM
- ✅ Обязательная структура ответа

### TaskAssistantService
- ✅ Улучшенный анализ намерений с четкими правилами
- ✅ Детальная методология анализа задач
- ✅ Структурированный формат рекомендаций
- ✅ Требования к точности извлечения параметров

## Тестирование оптимизации

### Проверка через API

```bash
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "tinyllama",
    "messages": [
      {"role": "user", "content": "Что такое техническая поддержка?"}
    ]
  }'
```

### Оценка качества ответов

Проверьте:
- ✅ Точность ответов (соответствие фактам)
- ✅ Структурированность (четкие разделы)
- ✅ Релевантность (уместность ответа)
- ✅ Отсутствие повторений
- ✅ Использование контекста из тикетов/документации
