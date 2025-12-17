package com.example.aiadvent_1.rag

import android.content.Context
import android.util.Log
import com.example.aiadvent_1.llm.DeepSeekService
import com.example.aiadvent_1.models.ChatMessageRequest
import com.example.aiadvent_1.models.Usage
import com.example.aiadvent_1.rag.indexing.DocumentDatabase
import com.example.aiadvent_1.rag.indexing.DocumentSearcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RAGService(
    private val context: Context,
    private val deepSeekService: DeepSeekService = DeepSeekService(),
    private val documentSearcher: DocumentSearcher = DocumentSearcher(context)
) {
    
    companion object {
        private const val TAG = "RAGService"
        private const val DEFAULT_TOP_K = 3
    }
    
    suspend fun generateResponseWithRAG(
        question: String,
        topK: Int = DEFAULT_TOP_K
    ): RAGResponse = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        
        try {
            Log.d(TAG, "Поиск релевантных чанков для вопроса: \"$question\"")
            val searchResults = documentSearcher.searchSimilarChunks(question, topK)
            
            if (searchResults.isEmpty()) {
                Log.w(TAG, "Релевантные чанки не найдены, используем обычный режим")
                val result = deepSeekService.sendMessage(
                    messages = listOf(ChatMessageRequest(role = "user", content = question))
                )
                val response = result.getOrNull()
                val answer = response?.choices?.firstOrNull()?.message?.content ?: "Ошибка генерации ответа"
                return@withContext RAGResponse(
                    answer = answer,
                    retrievedChunks = emptyList(),
                    searchTime = System.currentTimeMillis() - startTime,
                    totalTime = System.currentTimeMillis() - startTime,
                    usage = response?.usage
                )
            }
            
            val searchTime = System.currentTimeMillis() - startTime
            Log.d(TAG, "Найдено ${searchResults.size} релевантных чанков за ${searchTime}ms")
            
            val database = DocumentDatabase.getDatabase(context)
            val dao = database.documentDao()
            
            val chunksWithContext = searchResults.map { result ->
                val document = dao.getDocumentById(result.documentId)
                RetrievedChunk(
                    text = result.chunk.text,
                    documentTitle = document?.title ?: "Неизвестный документ",
                    similarity = result.similarity,
                    documentId = result.documentId
                )
            }
            
            val contextText = buildContextPrompt(chunksWithContext)
            val enhancedPrompt = buildEnhancedPrompt(question, contextText)
            
            Log.d(TAG, "Сформирован промпт с контекстом (${enhancedPrompt.length} символов)")
            
            val llmStartTime = System.currentTimeMillis()
            val result = deepSeekService.sendMessage(
                messages = listOf(ChatMessageRequest(role = "user", content = enhancedPrompt))
            )
            val response = result.getOrNull()
            val answer = response?.choices?.firstOrNull()?.message?.content ?: "Ошибка генерации ответа"
            val llmTime = System.currentTimeMillis() - llmStartTime
            
            val totalTime = System.currentTimeMillis() - startTime
            
            Log.d(TAG, "RAG ответ получен за ${totalTime}ms (поиск: ${searchTime}ms, LLM: ${llmTime}ms)")
            Log.d(TAG, "RAG usage: ${response?.usage}")
            
            RAGResponse(
                answer = answer,
                retrievedChunks = chunksWithContext,
                searchTime = searchTime,
                totalTime = totalTime,
                usage = response?.usage
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при генерации RAG ответа", e)
            val result = deepSeekService.sendMessage(
                messages = listOf(ChatMessageRequest(role = "user", content = question))
            )
            val response = result.getOrNull()
            val fallbackAnswer = response?.choices?.firstOrNull()?.message?.content ?: "Ошибка"
            RAGResponse(
                answer = "Ошибка при поиске контекста: ${e.message}\n\n${fallbackAnswer}",
                retrievedChunks = emptyList(),
                searchTime = 0,
                totalTime = System.currentTimeMillis() - startTime,
                usage = response?.usage
            )
        }
    }
    
    private fun buildContextPrompt(chunks: List<RetrievedChunk>): String {
        if (chunks.isEmpty()) return ""
        
        val contextBuilder = StringBuilder()
        contextBuilder.append("Релевантные фрагменты из документов:\n\n")
        
        chunks.forEachIndexed { index, chunk ->
            contextBuilder.append("--- Фрагмент ${index + 1} (из документа \"${chunk.documentTitle}\", сходство: ${String.format("%.2f", chunk.similarity)}) ---\n")
            contextBuilder.append(chunk.text)
            contextBuilder.append("\n\n")
        }
        
        return contextBuilder.toString()
    }
    
    private fun buildEnhancedPrompt(question: String, context: String): String {
        return """
            Используй следующую информацию из документов для ответа на вопрос пользователя.
            Если информация в контексте не полностью отвечает на вопрос, используй свои знания, но укажи, что это общая информация, а не из предоставленных документов.
            
            $context
            
            Вопрос пользователя: $question
            
            Ответь на вопрос, опираясь на предоставленный контекст из документов.
        """.trimIndent()
    }
}

data class RAGResponse(
    val answer: String,
    val retrievedChunks: List<RetrievedChunk>,
    val searchTime: Long,
    val totalTime: Long,
    val usage: Usage? = null
)

data class RetrievedChunk(
    val text: String,
    val documentTitle: String,
    val similarity: Float,
    val documentId: String
)
