#!/bin/bash

# Скрипт для тестирования PR Review
# Использование: ./test-pr-review.sh <PR_NUMBER> [GITHUB_TOKEN] [DEEPSEEK_API_KEY]

set -e

PR_NUMBER=${1:-1}
GITHUB_TOKEN=${2:-${GITHUB_TOKEN:-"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"}}
DEEPSEEK_API_KEY=${3:-${DEEPSEEK_API_KEY:-"sk-6cf38ad6d447491a91dd431618a5e150"}}

# Проверка обязательных параметров
if [ -z "$GITHUB_TOKEN" ]; then
    echo "Ошибка: GITHUB_TOKEN не установлен"
    echo "Использование: ./test-pr-review.sh <PR_NUMBER> [GITHUB_TOKEN] [DEEPSEEK_API_KEY]"
    echo "Или установите переменные окружения:"
    echo "  export GITHUB_TOKEN=your_token"
    echo "  export DEEPSEEK_API_KEY=your_key"
    exit 1
fi

if [ -z "$DEEPSEEK_API_KEY" ]; then
    echo "Ошибка: DEEPSEEK_API_KEY не установлен"
    echo "Использование: ./test-pr-review.sh <PR_NUMBER> [GITHUB_TOKEN] [DEEPSEEK_API_KEY]"
    exit 1
fi

# Определяем owner и repo из git remote
OWNER="alexey-prokopenko"
REPO="AiAdvent"

echo "=========================================="
echo "Тестирование PR Review"
echo "=========================================="
echo "Repository: $OWNER/$REPO"
echo "PR Number: $PR_NUMBER"
echo "=========================================="
echo ""

# Проверяем, что Ollama запущен
if ! curl -s http://localhost:11434/api/tags > /dev/null 2>&1; then
    echo "⚠️  Предупреждение: Ollama не запущен или недоступен"
    echo "   Запустите: ollama serve"
    echo ""
fi

# Переходим в директорию mcp-server
cd "$(dirname "$0")/mcp-server"

# Запускаем PR Review
echo "Запуск PR Review..."
echo ""

../gradlew run --console=plain --args="--pr-review --owner $OWNER --repo $REPO --pr-number $PR_NUMBER --github-token $GITHUB_TOKEN --api-key $DEEPSEEK_API_KEY"

