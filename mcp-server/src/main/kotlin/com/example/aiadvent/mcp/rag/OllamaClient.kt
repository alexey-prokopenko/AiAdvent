package com.example.aiadvent.mcp.rag

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

class OllamaClient(
    private val baseUrl: String = "http://localhost:11434"
) : AutoCloseable {
    
    private val json = Json { 
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    
    private val http = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 300_000 // 5 минут для генерации ответа
            connectTimeoutMillis = 30_000  // 30 секунд на подключение
            socketTimeoutMillis = 300_000  // 5 минут на чтение ответа
        }
    }
    
    suspend fun embed(text: String): FloatArray {
        try {
            val request = OllamaEmbeddingsRequest(model = "nomic-embed-text", prompt = text)
            val requestBody = json.encodeToString(request)
            
            val response: HttpResponse = http.post("$baseUrl/api/embeddings") {
                contentType(ContentType.Application.Json)
                setBody(requestBody)
            }
            
            if (!response.status.isSuccess()) {
                val errorText = response.bodyAsText()
                throw IllegalStateException("Ошибка от Ollama API (${response.status}): $errorText")
            }
            
            val rawResponse = response.bodyAsText()
            val embeddingsResponse = json.decodeFromString<OllamaEmbeddingsResponse>(rawResponse)
            
            if (embeddingsResponse.embedding.isEmpty()) {
                throw IllegalStateException("Эмбеддинг пустой в ответе от Ollama")
            }
            
            return embeddingsResponse.embedding.map { it.toFloat() }.toFloatArray()
            
        } catch (e: Exception) {
            throw IllegalStateException("Ошибка при получении эмбеддинга: ${e.message}", e)
        }
    }
    
    suspend fun chat(
        model: String,
        messages: List<OllamaChatMessage>,
        maxTokens: Int? = null,
        temperature: Double? = null
    ): OllamaChatResponse {
        try {
            val options = OllamaChatOptions(
                temperature = temperature,
                num_predict = maxTokens
            )
            
            val request = OllamaChatRequest(
                model = model,
                messages = messages,
                stream = false,
                options = if (maxTokens != null || temperature != null) options else null
            )
            
            val requestBody = json.encodeToString(request)
            
            val response: HttpResponse = http.post("$baseUrl/api/chat") {
                contentType(ContentType.Application.Json)
                setBody(requestBody)
            }
            
            if (!response.status.isSuccess()) {
                val errorText = response.bodyAsText()
                throw IllegalStateException("Ошибка от Ollama API (${response.status}): $errorText")
            }
            
            val rawResponse = response.bodyAsText()
            val chatResponse = json.decodeFromString<OllamaChatResponse>(rawResponse)
            
            if (!chatResponse.done) {
                throw IllegalStateException("Ответ от Ollama не завершен")
            }
            
            return chatResponse
            
        } catch (e: Exception) {
            throw IllegalStateException("Ошибка при получении ответа от Ollama: ${e.message}", e)
        }
    }
    
    override fun close() {
        http.close()
    }
}

