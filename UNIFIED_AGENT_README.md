# Unified AI Agent - Personal Assistant

Универсальный AI-агент, объединяющий лучшие функции из всех веток проекта в единого мощного личного помощника.

## 🎯 Основные возможности

### 1. **Двойной LLM-провайдер**
- **DeepSeek** - облачная модель для быстрых и качественных ответов
- **Ollama** - локальная модель для работы без интернета
- Автоматическое переключение при недоступности облачного сервиса
- Единый роутер для управления провайдерами

### 2. **MCP Integration (Model Context Protocol)**
- Поддержка MCP-инструментов из task-13
- Function calling для расширения возможностей агента
- HTTP и Stdio транспорты для подключения к MCP-серверам
- Автоматическая интеграция инструментов в LLM API

### 3. **RAG (Retrieval-Augmented Generation)**
- Индексация документов с эмбеддингами через Ollama
- Семантический поиск по документам
- Векторное хранилище в Room Database
- Автоматическое добавление контекста в ответы

### 4. **Speech Recognition**
- Голосовой ввод через Android Speech Recognition API
- Поддержка русского и других языков
- Визуальная индикация записи
- Обработка ошибок и таймаутов

### 5. **Персонализация**
- Профиль пользователя (имя, интересы, привычки, режим дня)
- Адаптация стиля общения под предпочтения
- Хранение в DataStore для персистентности

### 6. **История и статистика**
- Сохранение всех сообщений в Room Database
- Отслеживание использования токенов
- Статистика по сессиям и общая
- Экспорт/импорт истории

## 📁 Архитектура проекта

```
app/src/main/java/com/example/aiadvent_1/
├── MainActivity.kt              # Точка входа
├── MainScreen.kt               # Навигация между вкладками
│
├── llm/                        # LLM провайдеры
│   ├── LLMRouter.kt           # Роутер между провайдерами
│   ├── DeepSeekService.kt     # DeepSeek API
│   └── OllamaService.kt       # Ollama локальная модель
│
├── mcp/                        # Model Context Protocol
│   ├── McpClient.kt           # Клиент для MCP серверов
│   ├── McpModels.kt           # Модели данных
│   └── McpIntegrationService.kt # Интеграция с LLM
│
├── rag/                        # Retrieval-Augmented Generation
│   ├── RAGService.kt          # Основной RAG сервис
│   ├── embeddings/            # Эмбеддинги
│   │   └── OllamaEmbeddingClient.kt
│   └── indexing/              # Индексация документов
│       ├── DocumentIndexer.kt
│       ├── DocumentSearcher.kt
│       ├── TextChunker.kt
│       ├── DocumentDatabase.kt
│       ├── DocumentDao.kt
│       └── DocumentEntity.kt
│
├── speech/                     # Голосовой ввод
│   └── SpeechRecognitionManager.kt
│
├── profile/                    # Профиль пользователя
│   ├── UserProfile.kt
│   └── UserProfileRepository.kt
│
├── chat/                       # История чатов
│   ├── ChatHistoryDatabase.kt
│   ├── ChatHistoryDao.kt
│   └── ChatMessageEntity.kt
│
├── viewmodels/                 # ViewModels
│   └── UnifiedViewModel.kt    # Основная ViewModel
│
├── models/                     # Модели данных
│   ├── ChatApiModels.kt       # LLM API модели
│   ├── ChatMessage.kt         # Сообщение чата
│   └── TokenStats.kt          # Статистика токенов
│
└── ui/                         # UI компоненты
    ├── screens/
    │   ├── ChatTab.kt         # Вкладка чата
    │   ├── DocumentsTab.kt    # Управление документами
    │   └── SettingsTab.kt     # Настройки
    └── theme/                 # Тема приложения
```

## 🔧 Используемые технологии

### Основные
- **Kotlin** - язык программирования
- **Jetpack Compose** - современный UI фреймворк
- **Coroutines** - асинхронное программирование
- **Room** - локальная база данных
- **DataStore** - хранение настроек

### Сети и API
- **Retrofit** - HTTP клиент
- **OkHttp** - сетевой слой
- **Gson** - JSON сериализация

### Навигация
- **Navigation Compose** - навигация между экранами

### AI и ML
- **DeepSeek API** - облачная LLM
- **Ollama** - локальные модели
- **Android Speech Recognition** - распознавание речи

## 🚀 Начало работы

### Требования
- Android Studio Arctic Fox или новее
- Android SDK 24+
- Ollama (опционально, для локальных моделей и RAG)

### Настройка

1. **Клонируйте репозиторий**
```bash
git checkout task31
```

2. **Настройте API ключи**
Создайте файл `local.properties` на основе `local.properties.example`:
```properties
GEMINI_API_KEY=your_key_here
DEEPSEEK_API_KEY=your_key_here
```

3. **Настройте Ollama (опционально)**
```bash
# Установите Ollama
curl https://ollama.ai/install.sh | sh

# Скачайте модели
ollama pull mistral:7b
ollama pull nomic-embed-text
```

4. **Соберите проект**
```bash
./gradlew assembleDebug
```

## 💡 Использование

### Базовый чат
1. Откройте вкладку "Чат"
2. Выберите провайдера (DeepSeek/Ollama)
3. Начните диалог

### RAG с документами
1. Откройте вкладку "Документы"
2. Добавьте текстовые файлы
3. Включите RAG в настройках
4. Задавайте вопросы по документам в чате

### Настройка профиля
1. Откройте вкладку "Настройки"
2. Заполните профиль (имя, интересы)
3. Агент будет использовать эту информацию для персонализации

### MCP инструменты
1. Запустите MCP сервер
2. Настройте подключение в коде
3. Инструменты автоматически доступны агенту

## 📊 Статистика и мониторинг

Вкладка "Настройки" показывает:
- Использование токенов (сессия и всего)
- Активные MCP инструменты
- Количество проиндексированных документов
- Текущий LLM провайдер

## 🎨 UI/UX особенности

- **Material 3 Design** - современный дизайн
- **Dark/Light тема** - автоматическое переключение
- **Адаптивность** - работает на разных размерах экранов
- **Анимации** - плавные переходы между экранами
- **Индикаторы состояния** - четкая обратная связь

## 🔐 Безопасность и приватность

- **Локальное хранение** - данные хранятся только на устройстве
- **Ollama опция** - полностью оффлайн работа
- **Шифрование** - Room Database с шифрованием (опционально)

## 🐛 Известные ограничения

1. MCP поддержка требует запущенного MCP сервера
2. RAG требует Ollama для эмбеддингов
3. Speech Recognition требует интернета на некоторых устройствах

## 🔮 Будущие улучшения

- [ ] Потоковая передача ответов (streaming)
- [ ] Голосовой вывод (TTS)
- [ ] Больше MCP инструментов из коробки
- [ ] Поддержка изображений
- [ ] Экспорт чатов в разных форматах
- [ ] Мультимодальные модели

## 📝 Источники функций

Проект объединяет лучшие наработки из следующих веток:
- **task2** - Yandex API, JSON formatting
- **task6** - HuggingFace интеграция
- **task8** - Token tracking
- **task-12 to task15** - MCP integration
- **task16-18** - RAG система
- **task20** - Chat history
- **task25** - Ollama integration
- **task30** - User profile
- **task31** - Speech recognition

## 📄 Лицензия

Этот проект создан в образовательных целях.

## 🤝 Контакты

Для вопросов и предложений создайте issue в репозитории.

---

**Сделано с ❤️ используя Kotlin и Jetpack Compose**
