#!/bin/bash

# Скрипт для проверки доступных моделей и вариантов квантования

VPS_IP="46.17.40.87"
VPS_USER="root"

echo "=========================================="
echo "Проверка доступных моделей Ollama"
echo "=========================================="
echo ""

ssh "$VPS_USER@$VPS_IP" << 'ENDSSH'
    echo "=== Установленные модели ==="
    ollama list
    echo ""
    
    echo "=== Попытка найти доступные варианты tinyllama ==="
    echo "Проверка доступных тегов для tinyllama..."
    
    # Попробуем разные варианты квантования
    echo ""
    echo "Попытка загрузить tinyllama:q4_0..."
    ollama pull tinyllama:q4_0 2>&1 | head -5 || echo "Не доступен"
    
    echo ""
    echo "Попытка загрузить tinyllama:q4_k_s..."
    ollama pull tinyllama:q4_k_s 2>&1 | head -5 || echo "Не доступен"
    
    echo ""
    echo "=== Информация о текущей модели ==="
    ollama show tinyllama 2>&1 | head -20 || echo "Модель не найдена"
ENDSSH

echo ""
echo "=== Рекомендации ==="
echo "Если квантованные версии недоступны, можно:"
echo "1. Использовать tinyllama:latest (текущая)"
echo "2. Уменьшить max_tokens в запросах"
echo "3. Увеличить таймауты (уже сделано)"
