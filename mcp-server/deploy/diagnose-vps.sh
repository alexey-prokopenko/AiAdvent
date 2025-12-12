#!/bin/bash

# Скрипт для диагностики проблем с chat-api на VPS
# VPS: root@46.17.40.87

VPS_IP="46.17.40.87"
VPS_USER="root"

echo "=========================================="
echo "Диагностика chat-api на VPS"
echo "=========================================="
echo ""

ssh "$VPS_USER@$VPS_IP" << 'ENDSSH'
    echo "=== 1. Статус chat-api сервиса ==="
    sudo systemctl status chat-api --no-pager -l | head -25
    echo ""
    
    echo "=== 2. Статус ollama сервиса ==="
    sudo systemctl status ollama --no-pager -l | head -15
    echo ""
    
    echo "=== 3. Последние 30 строк логов chat-api ==="
    sudo journalctl -u chat-api -n 30 --no-pager
    echo ""
    
    echo "=== 4. Проверка порта 8080 ==="
    if sudo netstat -tlnp 2>/dev/null | grep -q ":8080"; then
        echo "✅ Порт 8080 слушается:"
        sudo netstat -tlnp | grep ":8080"
    else
        echo "❌ Порт 8080 НЕ слушается"
    fi
    echo ""
    
    echo "=== 5. Проверка Ollama API ==="
    if curl -s --max-time 5 http://localhost:11434/api/tags > /dev/null 2>&1; then
        echo "✅ Ollama доступен"
        curl -s http://localhost:11434/api/tags | head -3
    else
        echo "❌ Ollama недоступен на localhost:11434"
    fi
    echo ""
    
    echo "=== 6. Проверка health endpoint ==="
    if curl -s --max-time 5 http://localhost:8080/v1/health > /dev/null 2>&1; then
        echo "✅ Health endpoint отвечает:"
        curl -s http://localhost:8080/v1/health
    else
        echo "❌ Health endpoint не отвечает"
    fi
    echo ""
    
    echo "=== 7. Проверка Java ==="
    if command -v java &> /dev/null; then
        echo "✅ Java установлена:"
        java -version 2>&1 | head -1
    else
        echo "❌ Java не установлена"
    fi
    echo ""
    
    echo "=== 8. Проверка JAR файла ==="
    if [ -f /opt/chat-api/chat-api.jar ]; then
        echo "✅ JAR файл существует:"
        ls -lh /opt/chat-api/chat-api.jar
    else
        echo "❌ JAR файл не найден: /opt/chat-api/chat-api.jar"
    fi
    echo ""
    
    echo "=== 9. Проверка firewall (ufw) ==="
    if command -v ufw &> /dev/null; then
        echo "Статус UFW:"
        sudo ufw status | head -5
    fi
    echo ""
    
    echo "=========================================="
    echo "Диагностика завершена"
    echo "=========================================="
ENDSSH

echo ""
echo "Для просмотра логов в реальном времени:"
echo "  ssh $VPS_USER@$VPS_IP 'sudo journalctl -u chat-api -f'"
