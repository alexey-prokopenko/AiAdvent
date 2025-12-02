# MCP Server для AiAdvent

Локальный MCP сервер для работы с документацией проекта через RAG и MCP инструменты.

## Возможности

- **RAG (Retrieval-Augmented Generation)**: Семантический поиск по документации проекта
- **MCP Tools**: Интеграция с git (получение текущей ветки)
- **Команда /help**: Ответы на вопросы о структуре проекта
- **Поддержка разных проектов**: Работа с любым проектом через указание пути

## Требования

- Java 11+
- Ollama установлен и запущен локально (http://localhost:11434)
- Модель `nomic-embed-text` должна быть установлена в Ollama
- API ключ DeepSeek

## Установка модели Ollama

```bash
ollama pull nomic-embed-text
```

## Запуск

### Базовый запуск (текущий проект)

API ключ DeepSeek берется из DeepSeekService по умолчанию:

```bash
cd mcp-server
../gradlew run --console=plain
```

### Работа с другим проектом

**Способ 1: Через аргумент командной строки**

```bash
cd mcp-server
../gradlew run --console=plain --args="--project /path/to/other/project"
```

**Способ 2: Через переменную окружения**

```bash
export PROJECT_PATH="/path/to/other/project"
cd mcp-server
../gradlew run --console=plain
```

**Способ 3: С указанием API ключа**

```bash
../gradlew run --console=plain --args="--project /path/to/project --api-key your-api-key"
```

### Неинтерактивный режим (одна команда)

```bash
../gradlew run --args="--project /path/to/project --help 'Какова архитектура проекта?'"
```

## Использование

После запуска сервер:
1. Индексирует README.md и файлы из project/docs/ указанного проекта
2. Зарегистрирует инструменты (semantic_search, git_branch)
3. Будет готов к обработке команд

### Команды

- `/help <вопрос>` - Получить ответ на вопрос о проекте
- `help <вопрос>` - То же самое (без слэша)
- `start review <owner> <repo> <pr-number>` - Запустить автоматическое ревью Pull Request
- `start review <owner>/<repo>#<pr-number>` - Запустить ревью PR (короткий формат)
- `exit` - Завершить работу сервера

### Примеры

```
> /help Какова архитектура проекта?
> /help Какая текущая ветка?
> /help Какие зависимости используются?
> /help Как работает API?
> start review alexey-prokopenko Contacts 2
> start review alexey-prokopenko/Contacts#2
```

**Примечание**: Для команды `start review` требуется GitHub токен. Установите переменную окружения `GITHUB_TOKEN` или укажите токен в команде (последний параметр).

## Структура

```
mcp-server/
├── src/main/kotlin/com/example/aiadvent/mcp/
│   ├── core/           # Базовая система инструментов
│   ├── rag/            # RAG компоненты (Ollama, VectorDb)
│   ├── mcp/            # MCP инструменты (Git)
│   ├── llm/            # LLM клиент для DeepSeek API
│   ├── help/           # Обработчик команды /help
│   └── Main.kt         # Точка входа
└── build.gradle.kts
```

## Инструменты

### semantic_search
Семантический поиск по документации проекта.

Параметры:
- `query` (string) - Поисковый запрос

### git_branch
Получение названия текущей git ветки указанного проекта.

Параметры: нет

## Поддержка разных проектов

Сервер может работать с любым проектом через:
- **Локальный путь** к проекту
- **GitHub репозиторий** (автоматическое клонирование)

### Локальный проект

Укажите путь к проекту через:
- Аргумент `--project` или `-p`
- Переменную окружения `PROJECT_PATH`

### GitHub репозиторий

Укажите GitHub репозиторий в любом из форматов:
- `owner/repo` (например: `microsoft/vscode`)
- `https://github.com/owner/repo`
- `github.com/owner/repo`

Сервер автоматически:
- Клонирует репозиторий во временную директорию
- Обновит существующий клон при повторном использовании
- Проиндексирует документацию

Проект должен содержать:
- `README.md` (будет проиндексирован)
- `project/docs/` (опционально, все .md и .txt файлы будут проиндексированы)

## Примеры использования с разными проектами

### Локальные проекты

```bash
# Анализ проекта MyProject
../gradlew run --console=plain --args="--project ~/Projects/MyProject"

# Анализ с кастомным API ключом
../gradlew run --console=plain --args="--project ~/Projects/OtherProject --api-key sk-xxx"

# Быстрый вопрос о проекте
../gradlew run --args="--project ~/Projects/MyProject --help 'Какова структура проекта?'"
```

### GitHub репозитории

```bash
# Анализ репозитория из GitHub
../gradlew run --console=plain --args="--project microsoft/vscode"

# Или с полным URL
../gradlew run --console=plain --args="--project https://github.com/microsoft/vscode"

# Быстрый вопрос о GitHub проекте
../gradlew run --args="--project owner/repo --help 'Какова архитектура проекта?'"

# Через переменную окружения
export PROJECT_PATH="microsoft/vscode"
../gradlew run --console=plain
```
