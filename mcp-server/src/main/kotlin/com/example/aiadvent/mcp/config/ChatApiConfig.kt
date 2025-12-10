package com.example.aiadvent.mcp.config

data class ChatApiConfig(
    val ollamaUrl: String = "http://localhost:11434",
    val port: Int = 8080,
    val modelName: String = "tinyllama",
    val host: String = "0.0.0.0"
) {
    companion object {
        fun fromEnvironment(): ChatApiConfig {
            return ChatApiConfig(
                ollamaUrl = System.getenv("OLLAMA_URL") ?: "http://localhost:11434",
                port = System.getenv("PORT")?.toIntOrNull() ?: 8080,
                modelName = System.getenv("MODEL_NAME") ?: "tinyllama",
                host = System.getenv("HOST") ?: "0.0.0.0"
            )
        }
    }
}
