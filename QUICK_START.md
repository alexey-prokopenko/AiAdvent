# Быстрый старт - Индексация документов

## 📋 Чеклист действий

### ✅ Шаг 1: Установка Ollama (5 минут)

```bash
# 1. Установите Ollama
brew install --cask ollama  # macOS
# или скачайте с https://ollama.com

# 2. Запустите сервер
ollama serve &

# 3. Скачайте модель для эмбеддингов
ollama pull nomic-embed-text

# 4. Проверьте установку
ollama list
```

**Результат:** Должна быть видна модель `nomic-embed-text:latest`

---

### ✅ Шаг 2: Настройка Android проекта (2 минуты)

1. Откройте Android Studio
2. Синхронизируйте проект: `File → Sync Project with Gradle Files`
3. Дождитесь загрузки зависимостей
4. Проверьте, что нет ошибок компиляции

**Результат:** Проект успешно собирается

---

### ✅ Шаг 3: Настройка подключения (1 минута)

**Для Android эмулятора:**
- Откройте `embeddings/OllamaClient.kt`
- Измените `baseUrl` на `"http://10.0.2.2:11434"`

**Для физического устройства:**
- Узнайте IP компьютера: `ifconfig` (macOS/Linux) или `ipconfig` (Windows)
- Измените `baseUrl` на `"http://YOUR_IP:11434"`

---

### ✅ Шаг 4: Первый тест (3 минуты)

Добавьте в ваше приложение (например, в `MainActivity`):

```kotlin
lifecycleScope.launch {
    val indexer = DocumentIndexer(this@MainActivity)
    
    val docId = indexer.indexDocument(
        title = "Тест",
        content = "Это тестовый документ для проверки работы.",
        source = "test"
    )
    
    Log.d("Test", "✅ Документ проиндексирован: $docId")
}
```

Запустите приложение и проверьте Logcat.

**Результат:** В логах должно быть сообщение об успешной индексации

---

### ✅ Шаг 5: Использование (готово!)

```kotlin
// Индексация документа
val indexer = DocumentIndexer(context)
val docId = indexer.indexDocument(
    title = "Мой документ",
    content = "Текст...",
    source = "file_path"
)

// Поиск похожих документов
val searcher = DocumentSearcher(context)
val results = searcher.searchSimilarChunks("ваш запрос", topK = 5)
```

---

## ⚠️ Частые проблемы

| Проблема | Решение |
|----------|---------|
| Не подключается к Ollama | Проверьте, что `ollama serve &` запущен |
| Модель не найдена | Выполните `ollama pull nomic-embed-text` |
| Ошибка на эмуляторе | Используйте `10.0.2.2` вместо `localhost` |
| Ошибки компиляции | Синхронизируйте Gradle проект |

---

## 📚 Дополнительная информация

См. подробную инструкцию в `SETUP_INSTRUCTIONS.md`

