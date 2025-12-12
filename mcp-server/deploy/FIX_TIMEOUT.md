# Исправление проблемы timeout

## Проблема
Timeout возникает из-за того, что модель генерирует ответ дольше, чем установлен таймаут в Android приложении.

## Решение 1: Увеличены таймауты в Android приложении ✅

Уже исправлено в `DeepSeekService.kt`:
- `readTimeout`: 50 секунд → **120 секунд** (2 минуты)

Теперь нужно пересобрать Android приложение.

## Решение 2: Использование квантованной модели (рекомендуется)

Квантованная модель работает быстрее. Проверьте, какая модель используется:

```bash
ssh root@46.17.40.87
ollama list
```

Если используется `tinyllama:latest`, переключитесь на квантованную:

```bash
# Загрузите квантованную модель
ollama pull tinyllama:q4_k_m

# Обновите service файл
sudo nano /etc/systemd/system/chat-api.service
# Измените:
# Environment="MODEL_NAME=tinyllama:q4_k_m"

# Перезапустите
sudo systemctl daemon-reload
sudo systemctl restart chat-api
```

## Решение 3: Уменьшение max_tokens

Если модель все еще медленная, уменьшите max_tokens в запросе:

В `DeepSeekService.kt` измените:
```kotlin
max_tokens = 2000  // Было
max_tokens = 512   // Для более быстрых ответов
```

## Решение 4: Проверка производительности

Запустите тест производительности:

```bash
./mcp-server/deploy/check-model-performance.sh
```

Это покажет, сколько времени занимает генерация ответа.

## Шаги для применения исправлений

### 1. Пересоберите Android приложение

```bash
cd /Users/aleksey.prokopenko/StudioProjects/AiAdvent
./gradlew :app:assembleDebug
# или через Android Studio: Build -> Rebuild Project
```

### 2. Установите обновленное приложение на устройство

### 3. (Опционально) Переключитесь на квантованную модель

```bash
ssh root@46.17.40.87
ollama pull tinyllama:q4_k_m
sudo sed -i 's/MODEL_NAME=tinyllama/MODEL_NAME=tinyllama:q4_k_m/' /etc/systemd/system/chat-api.service
sudo systemctl daemon-reload
sudo systemctl restart chat-api
```

## Проверка

После применения исправлений:
1. Откройте приложение
2. Отправьте "Привет"
3. Должно работать без timeout

## Если проблема сохраняется

Проверьте логи на VPS:
```bash
ssh root@46.17.40.87
sudo journalctl -u chat-api -f
```

Ищите ошибки или долгие запросы к Ollama.
