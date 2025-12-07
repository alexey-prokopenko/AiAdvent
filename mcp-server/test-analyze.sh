#!/bin/bash

# Простой тестовый скрипт для проверки команды /analyze
# Использование: ./test-analyze.sh owner/repo

REPO="${1:-octocat/Hello-World}"

echo "=========================================="
echo "Тест команды /analyze"
echo "Репозиторий: $REPO"
echo "=========================================="
echo ""
echo "Запустите сервер командой:"
echo "  cd mcp-server"
echo "  ../gradlew run --console=plain"
echo ""
echo "Затем в интерактивном режиме введите:"
echo "  /analyze $REPO"
echo ""
echo "Или запустите этот скрипт с репозиторием:"
echo "  ./test-analyze.sh microsoft/vscode"
echo ""
