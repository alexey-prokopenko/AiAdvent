#!/bin/bash

# Скрипт установки и настройки Chat API сервера на VPS
# Для Debian 11 (и совместимых систем)

echo "=========================================="
echo "Установка Chat API сервера на VPS"
echo "=========================================="

# Обновление системы
echo "Обновление системы..."

# Отключение проблемных репозиториев backports (если есть ошибки)
if grep -q "bullseye-backports" /etc/apt/sources.list /etc/apt/sources.list.d/*.list 2>/dev/null; then
    echo "Отключение проблемного репозитория backports..."
    sed -i '/bullseye-backports/d' /etc/apt/sources.list /etc/apt/sources.list.d/*.list 2>/dev/null || true
fi

# Обновление списка пакетов (игнорируем ошибки с backports)
set +e  # Временно отключаем остановку при ошибках
apt-get update
UPDATE_EXIT_CODE=$?
set -e  # Включаем обратно

if [ $UPDATE_EXIT_CODE -ne 0 ]; then
    echo "Предупреждение: некоторые репозитории недоступны, продолжаем установку..."
fi

apt-get upgrade -y

# Установка необходимых пакетов
echo "Установка необходимых пакетов..."
apt-get install -y curl wget unzip openjdk-11-jdk

# Установка Ollama
echo "Установка Ollama..."
curl -fsSL https://ollama.com/install.sh | sh

# Запуск Ollama сервиса
echo "Запуск Ollama..."
systemctl enable ollama
systemctl start ollama

# Ожидание запуска Ollama
echo "Ожидание запуска Ollama..."
sleep 5

# Загрузка модели TinyLlama с оптимизированным квантованием
echo "Загрузка модели TinyLlama с квантованием Q4_K_M (оптимальный баланс качества и производительности)..."
echo "Это может занять некоторое время..."
ollama pull tinyllama:q4_k_m

# Проверка установки модели
echo "Проверка установки модели..."
ollama list

# Настройка firewall (если установлен ufw)
if command -v ufw &> /dev/null; then
    echo "Настройка firewall..."
    ufw allow 8080/tcp
    ufw allow 11434/tcp  # Ollama порт
    echo "Порты 8080 и 11434 открыты в firewall"
fi

# Создание директории для приложения
APP_DIR="/opt/chat-api"
echo "Создание директории для приложения: $APP_DIR"
mkdir -p $APP_DIR

echo "=========================================="
echo "Установка завершена!"
echo "=========================================="
echo ""
echo "Следующие шаги:"
echo "1. Скопируйте JAR файл приложения в $APP_DIR"
echo "2. Скопируйте chat-api.service в /etc/systemd/system/"
echo "3. Выполните: sudo systemctl daemon-reload"
echo "4. Выполните: sudo systemctl enable chat-api"
echo "5. Выполните: sudo systemctl start chat-api"
echo ""
echo "Проверка статуса: sudo systemctl status chat-api"
echo "Просмотр логов: sudo journalctl -u chat-api -f"
