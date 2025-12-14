# Текущие параметры модели LLM

## Параметры на сервере (VPS)

### Файл: `/etc/systemd/system/chat-api.service`

```ini
# Основные настройки
Environment="OLLAMA_URL=http://localhost:11434"
Environment="PORT=8080"
Environment="MODEL_NAME=tinyllama"
Environment="HOST=0.0.0.0"

# Параметры модели
Environment="TEMPERATURE=0.3"           # Низкая для точных ответов
Environment="MAX_TOKENS=2048"          # Максимум токенов в ответе
Environment="CONTEXT_WINDOW=4096"      # Размер контекстного окна
Environment="TOP_P=0.8"                # Nucleus sampling
Environment="TOP_K=30"                  # Ограничение словаря
Environment="REPEAT_PENALTY=1.15"      # Штраф за повторения
```

### Описание параметров:

- **Temperature: 0.3**
  - Низкая температура = более детерминированные, точные ответы
  - Меньше креативности, больше предсказуемости
  - Идеально для технической поддержки

- **Max Tokens: 2048**
  - Максимальная длина ответа в токенах
  - Можно уменьшить до 1024 или 512 для более быстрых ответов

- **Context Window: 4096**
  - Размер контекста, который модель может учитывать
  - Стандартное значение для tinyllama

- **Top P: 0.8**
  - Nucleus sampling - учитывает топ 80% вероятностей
  - Умеренное разнообразие ответов

- **Top K: 30**
  - Ограничивает выборку до 30 наиболее вероятных токенов
  - Ускоряет генерацию и повышает точность

- **Repeat Penalty: 1.15**
  - Штраф за повторение токенов
  - Предотвращает зацикливание модели

## Параметры в Android приложении

### Файл: `app/src/main/java/com/example/aiadvent_1/DeepSeekService.kt`

```kotlin
// Таймауты HTTP запросов
connectTimeout: 30 секунд
readTimeout: 120 секунд      // Увеличено с 50 до 120
writeTimeout: 30 секунд

// Параметры запроса
model: "tinyllama"
max_tokens: 512              // Уменьшено с 2000 до 512 для скорости
```

## Итоговая конфигурация

### На сервере:
- ✅ Temperature: 0.3 (низкая для точности)
- ✅ Max Tokens: 2048 (можно уменьшить до 1024)
- ✅ Context Window: 4096
- ✅ Top P: 0.8
- ✅ Top K: 30
- ✅ Repeat Penalty: 1.15

### В Android приложении:
- ✅ Read Timeout: 120 секунд (увеличено)
- ✅ Max Tokens в запросе: 512 (уменьшено для скорости)

## Рекомендации для дальнейшей оптимизации

### Если все еще есть timeout:

1. **Уменьшить MAX_TOKENS на сервере до 1024:**
   ```bash
   ./mcp-server/deploy/update-max-tokens.sh 1024
   ```

2. **Или до 512 для максимальной скорости:**
   ```bash
   ./mcp-server/deploy/update-max-tokens.sh 512
   ```

3. **Проверить производительность:**
   ```bash
   ./mcp-server/deploy/check-model-performance.sh
   ```

## Проверка текущих параметров на VPS

```bash
ssh root@46.17.40.87
# Проверить параметры в service файле
grep "Environment=" /etc/systemd/system/chat-api.service | grep -E "(TEMPERATURE|MAX_TOKENS|CONTEXT|TOP|REPEAT)"

# Проверить параметры в логах
sudo journalctl -u chat-api -n 30 --no-pager | grep -A 10 "Параметры модели"
```


