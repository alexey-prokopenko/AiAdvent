package com.example.aiadvent.mcp.config

data class ChatApiConfig(
    val ollamaUrl: String = "http://localhost:11434",
    val port: Int = 8080,
    val modelName: String = "tinyllama",
    val host: String = "0.0.0.0",
    // Параметры модели для оптимизации
    val temperature: Double = 0.3,
    val maxTokens: Int = 2048,
    val contextWindow: Int = 4096,
    val topP: Double = 0.8,
    val topK: Int = 30,
    val repeatPenalty: Double = 1.15
) {
    companion object {
        fun fromEnvironment(): ChatApiConfig {
            return ChatApiConfig(
                ollamaUrl = System.getenv("OLLAMA_URL") ?: "http://localhost:11434",
                port = System.getenv("PORT")?.toIntOrNull() ?: 8080,
                modelName = System.getenv("MODEL_NAME") ?: "tinyllama",
                host = System.getenv("HOST") ?: "0.0.0.0",
                // Параметры модели из переменных окружения с оптимизированными значениями по умолчанию
                temperature = System.getenv("TEMPERATURE")?.toDoubleOrNull() ?: 0.3,
                maxTokens = System.getenv("MAX_TOKENS")?.toIntOrNull() ?: 2048,
                contextWindow = System.getenv("CONTEXT_WINDOW")?.toIntOrNull() ?: 4096,
                topP = System.getenv("TOP_P")?.toDoubleOrNull() ?: 0.8,
                topK = System.getenv("TOP_K")?.toIntOrNull() ?: 30,
                repeatPenalty = System.getenv("REPEAT_PENALTY")?.toDoubleOrNull() ?: 1.15
            )
        }
    }
}
