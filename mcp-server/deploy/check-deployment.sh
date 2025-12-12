#!/bin/bash

# Скрипт для проверки развертывания

VPS_IP="46.17.40.87"
VPS_USER="root"

echo "=========================================="
echo "Проверка развертывания chat-api"
echo "=========================================="
echo ""

ssh "$VPS_USER@$VPS_IP" << 'ENDSSH'
    echo "=== Статус сервиса ==="
    sudo systemctl status chat-api --no-pager -l | head -25
    echo ""
    
    echo "=== Последние логи (ищем параметры модели) ==="
    sudo journalctl -u chat-api -n 30 --no-pager | grep -A 15 "Параметры модели" || echo "⚠️  Параметры модели не найдены"
    echo ""
    
    echo "=== Проверка версии JAR ==="
    ls -lh /opt/chat-api/chat-api.jar
    echo ""
    
    echo "=== Проверка health endpoint ==="
    curl -s http://localhost:8080/v1/health || echo "❌ Health endpoint не отвечает"
    echo ""
ENDSSH

echo ""
echo "Для просмотра логов в реальном времени:"
echo "  ssh $VPS_USER@$VPS_IP 'sudo journalctl -u chat-api -f'"
