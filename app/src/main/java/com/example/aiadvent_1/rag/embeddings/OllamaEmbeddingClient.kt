package com.example.aiadvent_1.rag.embeddings

import android.util.Log
import com.example.aiadvent_1.llm.OllamaService

/**
 * Клиент для получения эмбеддингов через Ollama
 * Использует OllamaService для согласованности
 */
class OllamaEmbeddingClient(
    private val ollamaService: OllamaService,
    private val embeddingModel: String = "nomic-embed-text"
) {
    
    suspend fun embed(text: String): FloatArray {
        try {
            val result = ollamaService.getEmbedding(text)
            
            return result.fold(
                onSuccess = { embedding ->
                    if (embedding.isEmpty()) {
                        throw IllegalStateException("Эмбеддинг пустой в ответе от Ollama")
                    }
                    Log.d("OllamaEmbeddingClient", "Эмбеддинг получен, размер: ${embedding.size}")
                    embedding.map { it.toFloat() }.toFloatArray()
                },
                onFailure = { error ->
                    Log.e("OllamaEmbeddingClient", "Ошибка при получении эмбеддинга: ${error.message}", error)
                    throw error
                }
            )
        } catch (e: Exception) {
            Log.e("OllamaEmbeddingClient", "Ошибка при получении эмбеддинга: ${e.message}", e)
            throw e
        }
    }
}
