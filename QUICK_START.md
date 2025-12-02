# Быстрый старт: PR Review

## Способ 1: Прямой запуск (рекомендуется)

Используйте скрипт для прямого запуска ревью:

```bash
export GITHUB_TOKEN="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"
./start-review.sh alexey-prokopenko Contacts 2
```

## Способ 2: Через интерактивный режим MCP сервера

1. Запустите MCP сервер:
```bash
cd mcp-server
export GITHUB_TOKEN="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"
../gradlew run --console=plain
```

2. В интерактивном режиме введите команду:
```
> start review alexey-prokopenko Contacts 2
```

## Способ 3: Через Gradle напрямую

```bash
cd mcp-server
export GITHUB_TOKEN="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"
../gradlew run --console=plain --args="--pr-review --owner alexey-prokopenko --repo Contacts --pr-number 2 --github-token $GITHUB_TOKEN --api-key sk-6cf38ad6d447491a91dd431618a5e150"
```

## Требования

- Ollama должен быть запущен: `ollama serve`
- Модель `nomic-embed-text` должна быть установлена: `ollama pull nomic-embed-text`
- GitHub токен установлен в переменной окружения `GITHUB_TOKEN`

