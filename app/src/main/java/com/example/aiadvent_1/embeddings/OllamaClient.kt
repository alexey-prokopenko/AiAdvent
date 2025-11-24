package com.example.aiadvent_1.embeddings

import android.util.Log
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class OllamaClient(
    private val baseUrl: String = "http://10.0.2.2:11434"
) : AutoCloseable {
    
    private val json = Json { 
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    
    private val http = HttpClient(CIO) {
        expectSuccess = false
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
            
            Log.d("OllamaClient", "Эмбеддинг получен, размер: ${embeddingsResponse.embedding.size}")
            return embeddingsResponse.embedding.map { it.toFloat() }.toFloatArray()
            
        } catch (e: Exception) {
            Log.e("OllamaClient", "Ошибка при получении эмбеддинга: ${e.message}", e)
            throw e
        }
    }
    
    override fun close() {
        http.close()
    }
}

