package com.example.aiadvent.mcp.llm

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.delay
import kotlinx.serialization.json.*

class LlmClient(
    private val apiKey: String,
    private val model: String = "deepseek-chat",
    private val baseUrl: String = "https://api.deepseek.com"
) {
    private val json = Json { 
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    
    private val http = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 120_000 // 2 минуты
            connectTimeoutMillis = 30_000  // 30 секунд
            socketTimeoutMillis = 120_000  // 2 минуты
        }
    }
    
    suspend fun send(
        messages: List<ChatMessageRequest>,
        tools: List<JsonObject>? = null,
        maxRetries: Int = 2
    ): ChatCompletionResponse {
        val payload = buildJsonObject {
            put("model", model)
            put("messages", Json.encodeToJsonElement(messages))
            if (tools != null && tools.isNotEmpty()) {
                put("tools", Json.encodeToJsonElement(tools))
            }
        }
        
        var lastException: Exception? = null
        
        repeat(maxRetries + 1) { attempt ->
            try {
                val response: HttpResponse = http.post("$baseUrl/v1/chat/completions") {
                    header("Authorization", "Bearer $apiKey")
                    contentType(ContentType.Application.Json)
                    setBody(payload)
                }
                
                if (!response.status.isSuccess()) {
                    val errorText = response.bodyAsText()
                    throw IllegalStateException("Ошибка от LLM API (${response.status}): $errorText")
                }
                
                return json.decodeFromString<ChatCompletionResponse>(response.bodyAsText())
            } catch (e: Exception) {
                lastException = e
                if (attempt < maxRetries) {
                    val delayMs = (attempt + 1) * 1000L // Экспоненциальная задержка
                    println("Повторная попытка ${attempt + 2}/${maxRetries + 1} через ${delayMs}ms...")
                    delay(delayMs)
                }
            }
        }
        
        throw IllegalStateException("Не удалось получить ответ после ${maxRetries + 1} попыток: ${lastException?.message}", lastException)
    }
    
    fun close() {
        http.close()
    }
}

