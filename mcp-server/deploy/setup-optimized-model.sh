#!/bin/bash

# Скрипт для настройки оптимизированной модели с квантованием на VPS
# Использование: ./setup-optimized-model.sh [model_name] [quantization]

MODEL_NAME=${1:-"tinyllama"}
QUANTIZATION=${2:-"q4_k_m"}

echo "=========================================="
echo "Настройка оптимизированной модели"
echo "=========================================="
echo "Модель: $MODEL_NAME"
echo "Квантование: $QUANTIZATION"
echo ""

# Проверка доступности Ollama
if ! command -v ollama &> /dev/null; then
    echo "Ошибка: Ollama не установлен!"
    echo "Установите Ollama: curl -fsSL https://ollama.com/install.sh | sh"
    exit 1
fi

# Проверка статуса Ollama
if ! systemctl is-active --quiet ollama; then
    echo "Запуск Ollama..."
    systemctl start ollama
    sleep 3
fi

# Загрузка модели с квантованием
FULL_MODEL_NAME="${MODEL_NAME}:${QUANTIZATION}"
echo "Загрузка модели $FULL_MODEL_NAME..."
echo "Это может занять некоторое время в зависимости от размера модели..."
ollama pull "$FULL_MODEL_NAME"

# Проверка установки
echo ""
echo "Проверка установленных моделей:"
ollama list

echo ""
echo "=========================================="
echo "Модель успешно настроена!"
echo "=========================================="
echo ""
echo "Для использования этой модели обновите переменную окружения:"
echo "  MODEL_NAME=$FULL_MODEL_NAME"
echo ""
echo "Или в файле /etc/systemd/system/chat-api.service:"
echo "  Environment=\"MODEL_NAME=$FULL_MODEL_NAME\""
echo ""
echo "После обновления выполните:"
echo "  sudo systemctl daemon-reload"
echo "  sudo systemctl restart chat-api"
echo ""
