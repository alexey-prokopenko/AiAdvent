package com.example.aiadvent_1.rag

import android.content.Context
import android.util.Log
import com.example.aiadvent_1.DeepSeekService
import com.example.aiadvent_1.indexing.DocumentDatabase
import com.example.aiadvent_1.indexing.DocumentSearcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Сервис для RAG (Retrieval-Augmented Generation)
 * Реализует пайплайн: вопрос → поиск релевантных чанков → объединение с вопросом → запрос к LLM
 */
class RAGService(
    private val context: Context,
    private val deepSeekService: DeepSeekService = DeepSeekService(),
    private val documentSearcher: DocumentSearcher = DocumentSearcher(context)
) {
    
    companion object {
        private const val TAG = "RAGService"
        private const val DEFAULT_TOP_K = 3 // Количество релевантных чанков для извлечения
    }
    
    /**
     * Генерирует ответ с использованием RAG
     * @param question Вопрос пользователя
     * @param topK Количество релевантных чанков для извлечения
     * @return Ответ модели с контекстом из документов
     */
    suspend fun generateResponseWithRAG(
        question: String,
        topK: Int = DEFAULT_TOP_K
    ): RAGResponse = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        
        try {
            // Шаг 1: Поиск релевантных чанков
            Log.d(TAG, "🔍 Поиск релевантных чанков для вопроса: \"$question\"")
            val searchResults = documentSearcher.searchSimilarChunks(question, topK)
            
            if (searchResults.isEmpty()) {
                Log.w(TAG, "⚠️ Релевантные чанки не найдены, используем обычный режим")
                val response = deepSeekService.generateResponse(question)
                return@withContext RAGResponse(
                    answer = response,
                    retrievedChunks = emptyList(),
                    searchTime = System.currentTimeMillis() - startTime,
                    totalTime = System.currentTimeMillis() - startTime
                )
            }
            
            val searchTime = System.currentTimeMillis() - startTime
            Log.d(TAG, "✅ Найдено ${searchResults.size} релевантных чанков за ${searchTime}ms")
            
            // Шаг 2: Получение информации о документах для чанков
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
            
            // Шаг 3: Формирование промпта с контекстом
            val contextText = buildContextPrompt(chunksWithContext)
            val enhancedPrompt = buildEnhancedPrompt(question, contextText)
            
            Log.d(TAG, "📝 Сформирован промпт с контекстом (${enhancedPrompt.length} символов)")
            
            // Шаг 4: Запрос к LLM с контекстом
            val llmStartTime = System.currentTimeMillis()
            val answer = deepSeekService.generateResponse(enhancedPrompt)
            val llmTime = System.currentTimeMillis() - llmStartTime
            
            val totalTime = System.currentTimeMillis() - startTime
            
            Log.d(TAG, "✅ RAG ответ получен за ${totalTime}ms (поиск: ${searchTime}ms, LLM: ${llmTime}ms)")
            
            RAGResponse(
                answer = answer,
                retrievedChunks = chunksWithContext,
                searchTime = searchTime,
                totalTime = totalTime
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ Ошибка при генерации RAG ответа", e)
            val fallbackResponse = deepSeekService.generateResponse(question)
            RAGResponse(
                answer = "Ошибка при поиске контекста: ${e.message}\n\n${fallbackResponse}",
                retrievedChunks = emptyList(),
                searchTime = 0,
                totalTime = System.currentTimeMillis() - startTime
            )
        }
    }
    
    /**
     * Формирует текст контекста из найденных чанков
     */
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
    
    /**
     * Формирует финальный промпт с вопросом и контекстом
     */
    private fun buildEnhancedPrompt(question: String, context: String): String {
        return """
            Используй следующую информацию из документов для ответа на вопрос пользователя.
            Если информация в контексте не полностью отвечает на вопрос, используй свои знания, но укажи, что это общая информация, а не из предоставленных документов.
            
            $context
            
            Вопрос пользователя: $question
            
            Ответь на вопрос, опираясь на предоставленный контекст из документов. Если в контексте нет полной информации, можешь дополнить ответ своими знаниями, но обязательно укажи это.
        """.trimIndent()
    }
}

/**
 * Результат RAG-запроса
 */
data class RAGResponse(
    val answer: String,
    val retrievedChunks: List<RetrievedChunk>,
    val searchTime: Long, // Время поиска в миллисекундах
    val totalTime: Long   // Общее время в миллисекундах
)

/**
 * Извлеченный релевантный чанк
 */
data class RetrievedChunk(
    val text: String,
    val documentTitle: String,
    val similarity: Float,
    val documentId: String
)

