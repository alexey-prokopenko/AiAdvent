#!/bin/bash

# Скрипт для проверки производительности модели и тестирования ответа

VPS_IP="46.17.40.87"
VPS_USER="root"

echo "=========================================="
echo "Проверка производительности модели"
echo "=========================================="
echo ""

# Тест 1: Проверка времени ответа через API
echo "=== Тест 1: Простой запрос через API ==="
echo "Отправка запроса 'Привет'..."
START_TIME=$(date +%s)
RESPONSE=$(curl -s -X POST http://$VPS_IP:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "tinyllama",
    "messages": [
      {"role": "user", "content": "Привет"}
    ]
  }' --max-time 120)
END_TIME=$(date +%s)
DURATION=$((END_TIME - START_TIME))

if [ $? -eq 0 ]; then
    echo "✅ Ответ получен за $DURATION секунд"
    echo "Ответ:"
    echo "$RESPONSE" | grep -o '"content":"[^"]*"' | head -1
else
    echo "❌ Timeout или ошибка после $DURATION секунд"
fi
echo ""

# Тест 2: Проверка модели в Ollama
echo "=== Тест 2: Проверка модели в Ollama ==="
ssh "$VPS_USER@$VPS_IP" << 'ENDSSH'
    echo "Список моделей:"
    ollama list
    echo ""
    
    echo "Проверка времени ответа Ollama напрямую:"
    time curl -s -X POST http://localhost:11434/api/generate \
      -H "Content-Type: application/json" \
      -d '{
        "model": "tinyllama",
        "prompt": "Привет",
        "stream": false
      }' > /dev/null
ENDSSH

echo ""
echo "=== Рекомендации ==="
echo "Если время ответа > 30 секунд, рекомендуется:"
echo "1. Использовать квантованную модель: tinyllama:q4_k_m"
echo "2. Увеличить таймауты в Android приложении"
echo "3. Проверить нагрузку на сервер"
