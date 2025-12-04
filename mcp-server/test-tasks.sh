#!/bin/bash

# Скрипт для тестирования функциональности управления задачами
# Использование: ./test-tasks.sh

set -e

echo "=========================================="
echo "Тестирование управления задачами"
echo "=========================================="
echo ""

# Проверка, что мы в правильной директории
if [ ! -f "build.gradle.kts" ]; then
    echo "Ошибка: запустите скрипт из директории mcp-server"
    exit 1
fi

# Проверка наличия CRM данных
if [ ! -f "data/crm_data.json" ]; then
    echo "Ошибка: файл data/crm_data.json не найден"
    exit 1
fi

echo "✓ Файлы данных найдены"
echo ""

# Создаем резервную копию CRM данных
if [ -f "data/crm_data.json" ]; then
    cp data/crm_data.json data/crm_data.json.backup
    echo "✓ Создана резервная копия: data/crm_data.json.backup"
fi

# Создаем временный файл с командами для тестирования
TEST_COMMANDS=$(cat <<'EOF'
Покажи задачи с приоритетом high
Покажи задачи с приоритетом medium
Создай задачу: исправить баг с валидацией email, приоритет high
Покажи задачи с приоритетом high и предложи, что делать первым
Что нужно сделать в первую очередь?
exit
EOF
)

echo "Запуск тестовых команд..."
echo ""
echo "Тестовые команды:"
echo "1. Покажи задачи с приоритетом high"
echo "2. Покажи задачи с приоритетом medium"
echo "3. Создай задачу: исправить баг с валидацией email, приоритет high"
echo "4. Покажи задачи с приоритетом high и предложи, что делать первым"
echo "5. Что нужно сделать в первую очередь?"
echo ""
echo "=========================================="
echo ""

# Запускаем сервер с тестовыми командами
echo "$TEST_COMMANDS" | ../gradlew run --console=plain --args="--project .." 2>&1 | tee test-tasks-output.log

echo ""
echo "=========================================="
echo "Тестирование завершено"
echo "Результаты сохранены в test-tasks-output.log"
echo ""
echo "Проверка созданных задач:"
if [ -f "data/crm_data.json" ]; then
    echo "Количество задач в файле:"
    # Используем jq если доступен, иначе простой grep
    if command -v jq &> /dev/null; then
        jq '.tickets | length' data/crm_data.json
        echo ""
        echo "Последние созданные задачи:"
        jq '.tickets[] | select(.id | startswith("ticket-")) | {id, title, priority, status}' data/crm_data.json
    else
        echo "Установите jq для детального просмотра: brew install jq"
        grep -c '"id"' data/crm_data.json || echo "Не удалось подсчитать задачи"
    fi
fi
echo ""
echo "Для восстановления исходных данных:"
echo "  cp data/crm_data.json.backup data/crm_data.json"
echo "=========================================="

