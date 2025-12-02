# Инструкция по тестированию PR Review

## Предварительные требования

1. **Ollama установлен и запущен**
   ```bash
   # Проверка, что Ollama запущен
   curl http://localhost:11434/api/tags
   
   # Если не установлен, установите:
   curl -fsSL https://ollama.com/install.sh | sh
   
   # Установите модель для эмбеддингов
   ollama pull nomic-embed-text
   ```

2. **API ключ DeepSeek**
   - Получите ключ на https://platform.deepseek.com/
   - Сохраните его в переменной окружения или используйте при запуске

3. **GitHub Token** (для тестирования с реальным PR)
   - Создайте Personal Access Token на GitHub
   - Права: `repo` (для доступа к PR)

## Способ 1: Локальное тестирование

### Тестирование с реальным PR из GitHub

```bash
cd mcp-server

# Замените значения на реальные:
# - owner: владелец репозитория (например, ваш GitHub username)
# - repo: название репозитория
# - pr-number: номер PR для тестирования
# - github-token: ваш GitHub Personal Access Token
# - api-key: ваш DeepSeek API ключ

../gradlew run --console=plain --args="--pr-review --owner YOUR_USERNAME --repo YOUR_REPO --pr-number 1 --github-token YOUR_GITHUB_TOKEN --api-key YOUR_DEEPSEEK_KEY"
```

### Пример с реальными значениями

```bash
../gradlew run --console=plain --args="--pr-review --owner aleksey-prokopenko --repo AiAdvent --pr-number 1 --github-token ghp_xxxxxxxxxxxx --api-key sk-xxxxxxxxxxxx"
```

### Тестирование с текущим проектом

Если вы хотите протестировать на PR из текущего репозитория:

```bash
# Убедитесь, что вы в корне проекта
cd /Users/aleksey.prokopenko/StudioProjects/AiAdvent

# Запустите с параметрами текущего репозитория
cd mcp-server
../gradlew run --console=plain --args="--pr-review --owner aleksey-prokopenko --repo AiAdvent --pr-number 1 --github-token \$GITHUB_TOKEN --api-key \$DEEPSEEK_API_KEY"
```

## Способ 2: Тестирование через GitHub Actions

### Шаг 1: Настройка секретов в GitHub

1. Перейдите в Settings → Secrets and variables → Actions
2. Добавьте секрет `DEEPSEEK_API_KEY` с вашим API ключом DeepSeek
3. `GITHUB_TOKEN` уже доступен автоматически в GitHub Actions

### Шаг 2: Создание тестового PR

1. Создайте новую ветку:
   ```bash
   git checkout -b test-pr-review
   ```

2. Внесите какие-либо изменения (например, добавьте комментарий в код):
   ```bash
   # Отредактируйте любой файл
   echo "# Test comment" >> README.md
   git add README.md
   git commit -m "Test: Add comment for PR review"
   git push origin test-pr-review
   ```

3. Создайте Pull Request на GitHub через веб-интерфейс

4. GitHub Actions автоматически запустится и выполнит ревью

5. Проверьте результаты:
   - Перейдите в Actions tab на GitHub
   - Найдите выполнение workflow "PR Review"
   - Откройте лог шага "Run PR Review"
   - Ревью будет выведено в консоль

## Способ 3: Тестирование отдельных компонентов

### Тест 1: Проверка получения diff из PR

Можно протестировать инструмент `github_pr_diff` отдельно, создав простой тестовый скрипт или используя интерактивный режим MCP сервера.

### Тест 2: Проверка RAG индексации

```bash
cd mcp-server
../gradlew run --console=plain --args="--help 'Какова архитектура проекта?'"
```

Это проверит, что RAG правильно индексирует документацию.

### Тест 3: Проверка LLM клиента

Убедитесь, что DeepSeek API доступен:

```bash
curl -X POST https://api.deepseek.com/v1/chat/completions \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "deepseek-chat",
    "messages": [{"role": "user", "content": "Hello"}]
  }'
```

## Ожидаемый результат

При успешном выполнении вы должны увидеть:

```
================================================================================
Анализ Pull Request: owner/repo#1
================================================================================

Индексация документации завершена. Всего чанков: X

================================================================================
РЕВЬЮ PULL REQUEST
================================================================================

1. **Общая оценка**
   [Краткое резюме изменений]

2. **Найденные проблемы**
   [Список проблем, если есть]

3. **Потенциальные баги**
   [Возможные баги]

4. **Советы по улучшению**
   [Рекомендации]

5. **Позитивные моменты**
   [Что сделано хорошо]

================================================================================
```

## Устранение проблем

### Ошибка: "Ollama не запущен"
```bash
# Запустите Ollama
ollama serve

# В другом терминале проверьте
ollama list
```

### Ошибка: "GitHub API error"
- Проверьте, что GitHub Token имеет права `repo`
- Убедитесь, что PR существует и доступен
- Проверьте формат токена (должен начинаться с `ghp_`)

### Ошибка: "DeepSeek API error"
- Проверьте правильность API ключа
- Убедитесь, что у вас есть доступ к API
- Проверьте баланс/лимиты на платформе DeepSeek

### Ошибка: "Empty diff received"
- PR может не содержать изменений
- Попробуйте другой PR с реальными изменениями

## Отладка

Для более подробного вывода добавьте логирование или запустите с флагами отладки:

```bash
# Включите подробный вывод Gradle
../gradlew run --console=plain --info --args="--pr-review ..."
```

## Примеры тестовых сценариев

### Сценарий 1: Простой PR с одним файлом
- Создайте PR, который изменяет только один файл
- Проверьте, что ревью корректно анализирует изменения

### Сценарий 2: PR с несколькими файлами
- Создайте PR с изменениями в нескольких файлах
- Убедитесь, что все файлы учитываются в ревью

### Сценарий 3: PR с большими изменениями
- Создайте PR с значительными изменениями
- Проверьте, что система обрабатывает большой diff

### Сценарий 4: PR без изменений в коде
- Создайте PR только с изменениями в документации
- Проверьте, что ревью адаптируется к типу изменений

