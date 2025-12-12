#!/bin/bash

# Скрипт для копирования chat-api.service на VPS
# Использование: ./copy-to-vps.sh user@vps-address

if [ -z "$1" ]; then
    echo "Использование: $0 user@vps-address"
    echo "Пример: $0 root@192.168.1.100"
    echo "Пример: $0 user@example.com"
    exit 1
fi

VPS_ADDRESS=$1
SERVICE_FILE="chat-api.service"
TEMP_PATH="/tmp/chat-api.service"
TARGET_PATH="/etc/systemd/system/chat-api.service"

echo "=========================================="
echo "Копирование chat-api.service на VPS"
echo "=========================================="
echo "VPS: $VPS_ADDRESS"
echo ""

# Проверка существования файла
if [ ! -f "$SERVICE_FILE" ]; then
    echo "Ошибка: Файл $SERVICE_FILE не найден!"
    echo "Убедитесь, что вы находитесь в директории deploy/"
    exit 1
fi

# Копирование файла на VPS
echo "Копирование файла на VPS..."
scp "$SERVICE_FILE" "$VPS_ADDRESS:$TEMP_PATH"

if [ $? -ne 0 ]; then
    echo "Ошибка при копировании файла!"
    exit 1
fi

echo "Файл успешно скопирован на VPS"
echo ""

# Выполнение команд на VPS
echo "Применение изменений на VPS..."
ssh "$VPS_ADDRESS" << 'ENDSSH'
    # Создание backup (если файл существует)
    if [ -f /etc/systemd/system/chat-api.service ]; then
        echo "Создание backup..."
        sudo cp /etc/systemd/system/chat-api.service /etc/systemd/system/chat-api.service.backup
    fi
    
    # Копирование нового файла
    echo "Копирование нового файла..."
    sudo cp /tmp/chat-api.service /etc/systemd/system/chat-api.service
    
    # Перезагрузка systemd
    echo "Перезагрузка systemd..."
    sudo systemctl daemon-reload
    
    # Перезапуск сервиса
    echo "Перезапуск сервиса chat-api..."
    sudo systemctl restart chat-api
    
    # Проверка статуса
    echo ""
    echo "Статус сервиса:"
    sudo systemctl status chat-api --no-pager -l
    
    echo ""
    echo "=========================================="
    echo "Готово! Проверьте логи:"
    echo "  sudo journalctl -u chat-api -f"
    echo "=========================================="
ENDSSH

if [ $? -eq 0 ]; then
    echo ""
    echo "✅ Успешно! Файл скопирован и применен на VPS"
else
    echo ""
    echo "❌ Ошибка при выполнении команд на VPS"
    echo "Выполните команды вручную:"
    echo "  ssh $VPS_ADDRESS"
    echo "  sudo cp /tmp/chat-api.service /etc/systemd/system/chat-api.service"
    echo "  sudo systemctl daemon-reload"
    echo "  sudo systemctl restart chat-api"
fi
