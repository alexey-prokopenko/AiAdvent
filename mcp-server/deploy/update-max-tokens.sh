#!/bin/bash

# Скрипт для обновления MAX_TOKENS в chat-api.service

VPS_IP="46.17.40.87"
VPS_USER="root"
NEW_MAX_TOKENS=${1:-1024}  # По умолчанию 1024

echo "=========================================="
echo "Обновление MAX_TOKENS в chat-api.service"
echo "=========================================="
echo "Новое значение: $NEW_MAX_TOKENS"
echo ""

ssh "$VPS_USER@$VPS_IP" << ENDSSH
    # Создание backup
    sudo cp /etc/systemd/system/chat-api.service /etc/systemd/system/chat-api.service.backup
    
    # Обновление MAX_TOKENS
    sudo sed -i "s/Environment=\"MAX_TOKENS=.*\"/Environment=\"MAX_TOKENS=$NEW_MAX_TOKENS\"/" /etc/systemd/system/chat-api.service
    
    # Проверка изменений
    echo "Проверка изменений:"
    grep "MAX_TOKENS" /etc/systemd/system/chat-api.service
    
    # Перезагрузка systemd
    echo ""
    echo "Перезагрузка systemd..."
    sudo systemctl daemon-reload
    
    # Перезапуск сервиса
    echo "Перезапуск сервиса..."
    sudo systemctl restart chat-api
    
    # Проверка статуса
    echo ""
    echo "Статус сервиса:"
    sudo systemctl status chat-api --no-pager -l | head -20
    
    echo ""
    echo "Проверка параметров в логах:"
    sudo journalctl -u chat-api -n 10 --no-pager | grep -A 2 "Max Tokens"
ENDSSH

echo ""
echo "✅ Готово! MAX_TOKENS обновлен до $NEW_MAX_TOKENS"
