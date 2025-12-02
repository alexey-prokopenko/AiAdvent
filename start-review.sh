#!/bin/bash

# Скрипт для запуска PR Review напрямую из командной строки
# Использование: ./start-review.sh <owner> <repo> <pr-number>

if [ $# -lt 3 ]; then
    echo "Использование: ./start-review.sh <owner> <repo> <pr-number>"
    echo "Пример: ./start-review.sh alexey-prokopenko Contacts 2"
    exit 1
fi

OWNER=$1
REPO=$2
PR_NUMBER=$3
GITHUB_TOKEN=${GITHUB_TOKEN:-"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"}
DEEPSEEK_API_KEY=${DEEPSEEK_API_KEY:-"sk-6cf38ad6d447491a91dd431618a5e150"}

if [ -z "$GITHUB_TOKEN" ]; then
    echo "Ошибка: GITHUB_TOKEN не установлен"
    exit 1
fi

cd "$(dirname "$0")/mcp-server"

echo "🔄 Запуск ревью PR: $OWNER/$REPO#$PR_NUMBER"
echo ""

../gradlew run --console=plain --args="--pr-review --owner $OWNER --repo $REPO --pr-number $PR_NUMBER --github-token $GITHUB_TOKEN --api-key $DEEPSEEK_API_KEY"

