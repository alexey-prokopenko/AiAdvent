# API Документация

## DeepSeek API

Приложение использует DeepSeek Chat API для генерации ответов.

### Параметры подключения

- **Base URL**: `https://api.deepseek.com/`
- **Model**: `deepseek-chat`
- **Endpoint**: `/v1/chat/completions`
- **Max Tokens**: 2000

### Timeout настройки

- Connect: 30 секунд
- Read: 50 секунд
- Write: 30 секунд

### Запрос

```json
{
  "model": "deepseek-chat",
  "messages": [
    {
      "role": "system",
      "content": "Ты - полезный ассистент. Отвечай на вопросы пользователя дружелюбно и информативно."
    },
    {
      "role": "user",
      "content": "Вопрос пользователя"
    }
  ],
  "max_tokens": 2000
}
```

### Ответ

```json
{
  "choices": [
    {
      "message": {
        "role": "assistant",
        "content": "Ответ модели"
      }
    }
  ],
  "usage": {
    "prompt_tokens": 100,
    "completion_tokens": 200,
    "total_tokens": 300
  }
}
```

## Системный промпт

Модель использует системный промпт для настройки поведения:
```
Ты - полезный ассистент. Отвечай на вопросы пользователя дружелюбно и информативно.
```

