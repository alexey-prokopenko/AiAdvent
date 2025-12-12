#!/bin/bash

# Скрипт для копирования chat-api.service на ваш VPS
# VPS данные:
# IP: 46.17.40.87
# Пользователь: root
# ОС: Debian 11 64bit

VPS_IP="46.17.40.87"
VPS_USER="root"
SERVICE_FILE="chat-api.service"

echo "=========================================="
echo "Копирование chat-api.service на VPS"
echo "=========================================="
echo "VPS: $VPS_USER@$VPS_IP"
echo ""

# Проверка существования файла
if [ ! -f "$SERVICE_FILE" ]; then
    echo "Ошибка: Файл $SERVICE_FILE не найден!"
    echo "Убедитесь, что вы находитесь в директории deploy/"
    exit 1
fi

# Копирование файла на VPS
echo "Копирование файла на VPS..."
echo "Вам будет предложено ввести пароль для root@$VPS_IP"
scp "$SERVICE_FILE" "$VPS_USER@$VPS_IP:/tmp/chat-api.service"

if [ $? -ne 0 ]; then
    echo ""
    echo "❌ Ошибка при копировании файла!"
    echo ""
    echo "Возможные причины:"
    echo "1. Неправильный пароль"
    echo "2. Проблемы с сетью"
    echo "3. SSH не настроен"
    echo ""
    echo "Попробуйте скопировать вручную:"
    echo "  scp $SERVICE_FILE $VPS_USER@$VPS_IP:/tmp/chat-api.service"
    exit 1
fi

echo ""
echo "✅ Файл успешно скопирован на VPS"
echo ""
echo "Теперь выполните на VPS следующие команды:"
echo ""
echo "  ssh $VPS_USER@$VPS_IP"
echo "  sudo cp /tmp/chat-api.service /etc/systemd/system/chat-api.service"
echo "  sudo systemctl daemon-reload"
echo "  sudo systemctl restart chat-api"
echo "  sudo systemctl status chat-api"
echo ""
echo "Или выполните автоматически (потребуется пароль еще раз):"
read -p "Применить изменения автоматически? (y/n): " -n 1 -r
echo
if [[ $REPLY =~ ^[Yy]$ ]]; then
    ssh "$VPS_USER@$VPS_IP" << 'ENDSSH'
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
        sudo systemctl status chat-api --no-pager -l | head -20
        
        echo ""
        echo "=========================================="
        echo "✅ Готово! Проверьте логи:"
        echo "  sudo journalctl -u chat-api -f"
        echo "=========================================="
ENDSSH
fi
