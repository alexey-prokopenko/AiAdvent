#!/bin/bash

# Скрипт для пересборки и развертывания обновленного JAR на VPS

VPS_IP="46.17.40.87"
VPS_USER="root"
JAR_NAME="chat-api.jar"
LOCAL_JAR="mcp-server/build/libs/$JAR_NAME"
REMOTE_PATH="/opt/chat-api/$JAR_NAME"

# Определяем корневую директорию проекта
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
PROJECT_ROOT="$( cd "$SCRIPT_DIR/../.." && pwd )"
MCP_SERVER_DIR="$PROJECT_ROOT/mcp-server"

echo "=========================================="
echo "Пересборка и развертывание chat-api"
echo "=========================================="
echo "Корневая директория проекта: $PROJECT_ROOT"
echo ""

# Переход в корневую директорию проекта
cd "$PROJECT_ROOT"

# Проверка наличия gradlew
if [ ! -f "gradlew" ]; then
    echo "Ошибка: gradlew не найден в корневой директории проекта!"
    echo "Текущая директория: $(pwd)"
    exit 1
fi

# Проверка наличия mcp-server
if [ ! -d "mcp-server" ]; then
    echo "Ошибка: директория mcp-server не найдена!"
    exit 1
fi

# Шаг 1: Пересборка JAR
echo "Шаг 1: Пересборка JAR файла..."
./gradlew :mcp-server:shadowChatApiJar

if [ $? -ne 0 ]; then
    echo "❌ Ошибка при сборке JAR!"
    exit 1
fi

# Проверка, что JAR создан
if [ ! -f "$MCP_SERVER_DIR/build/libs/$JAR_NAME" ]; then
    echo "❌ JAR файл не найден: $MCP_SERVER_DIR/build/libs/$JAR_NAME"
    exit 1
fi

echo "✅ JAR файл создан: $MCP_SERVER_DIR/build/libs/$JAR_NAME"
echo ""

# Шаг 2: Создание backup на VPS
echo "Шаг 2: Создание backup текущего JAR на VPS..."
ssh "$VPS_USER@$VPS_IP" << ENDSSH
    if [ -f $REMOTE_PATH ]; then
        sudo cp $REMOTE_PATH ${REMOTE_PATH}.backup.$(date +%Y%m%d_%H%M%S)
        echo "✅ Backup создан"
    else
        echo "⚠️  Старый JAR не найден, пропускаем backup"
    fi
ENDSSH

# Шаг 3: Копирование нового JAR
echo ""
echo "Шаг 3: Копирование нового JAR на VPS..."
echo "Вам будет предложено ввести пароль для $VPS_USER@$VPS_IP"
scp "$MCP_SERVER_DIR/build/libs/$JAR_NAME" "$VPS_USER@$VPS_IP:/tmp/$JAR_NAME"

if [ $? -ne 0 ]; then
    echo "❌ Ошибка при копировании JAR!"
    exit 1
fi

echo "✅ JAR скопирован на VPS"
echo ""

# Шаг 4: Установка JAR и перезапуск сервиса
echo "Шаг 4: Установка JAR и перезапуск сервиса..."
ssh "$VPS_USER@$VPS_IP" << 'ENDSSH'
    # Копирование JAR в нужное место
    sudo cp /tmp/chat-api.jar /opt/chat-api/chat-api.jar
    sudo chown root:root /opt/chat-api/chat-api.jar
    
    # Перезапуск сервиса
    echo "Перезапуск сервиса..."
    sudo systemctl restart chat-api
    
    # Небольшая задержка для запуска
    sleep 2
    
    # Проверка статуса
    echo ""
    echo "Статус сервиса:"
    sudo systemctl status chat-api --no-pager -l | head -30
    
    echo ""
    echo "Последние логи (проверка параметров модели):"
    sudo journalctl -u chat-api -n 20 --no-pager | grep -A 10 "Параметры модели" || echo "⚠️  Параметры модели не найдены в логах"
ENDSSH

echo ""
echo "=========================================="
echo "✅ Развертывание завершено!"
echo "=========================================="
echo ""
echo "Проверьте логи для подтверждения:"
echo "  ssh $VPS_USER@$VPS_IP 'sudo journalctl -u chat-api -f'"
echo ""
