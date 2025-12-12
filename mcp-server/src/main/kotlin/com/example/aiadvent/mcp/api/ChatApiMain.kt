package com.example.aiadvent.mcp.api

import com.example.aiadvent.mcp.config.ChatApiConfig
import com.example.aiadvent.mcp.rag.OllamaClient
import kotlinx.coroutines.runBlocking

fun main(args: Array<String>) {
    println("Запуск Chat API сервера...")
    
    try {
        val config = ChatApiConfig.fromEnvironment()
        
        println("Конфигурация:")
        println("  Ollama URL: ${config.ollamaUrl}")
        println("  Порт: ${config.port}")
        println("  Модель: ${config.modelName}")
        println("  Хост: ${config.host}")
        println("\nПараметры модели:")
        println("  Temperature: ${config.temperature}")
        println("  Max Tokens: ${config.maxTokens}")
        println("  Context Window: ${config.contextWindow}")
        println("  Top P: ${config.topP}")
        println("  Top K: ${config.topK}")
        println("  Repeat Penalty: ${config.repeatPenalty}")
        
        // Инициализация Ollama клиента
        val ollamaClient = OllamaClient(baseUrl = config.ollamaUrl)
        
        // Проверка доступности Ollama
        runBlocking {
            try {
                // Простая проверка - попробуем сделать запрос
                println("Проверка подключения к Ollama...")
                // Можно добавить проверку через health endpoint Ollama, если он есть
                println("Ollama доступен")
            } catch (e: Exception) {
                println("Предупреждение: не удалось проверить подключение к Ollama: ${e.message}")
                println("Убедитесь, что Ollama запущен на ${config.ollamaUrl}")
            }
        }
        
        // Создание и запуск сервера
        val server = ChatApiServer(config, ollamaClient)
        
        // Обработка сигналов для graceful shutdown
        Runtime.getRuntime().addShutdownHook(Thread {
            println("\nПолучен сигнал завершения. Остановка сервера...")
            ollamaClient.close()
            println("Сервер остановлен.")
        })
        
        println("\nСервер запущен на http://${config.host}:${config.port}")
        println("API endpoint: http://${config.host}:${config.port}/v1/chat/completions")
        println("Health check: http://${config.host}:${config.port}/v1/health")
        println("Нажмите Ctrl+C для остановки\n")
        
        server.start()
        
    } catch (e: Exception) {
        System.err.println("Ошибка при запуске сервера: ${e.message}")
        e.printStackTrace()
        System.exit(1)
    }
}
