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
 * Реализует пайплайн: вопрос → поиск релевантных чанков → фильтрация/реранкинг → объединение с вопросом → запрос к LLM
 */
class RAGService(
    private val context: Context,
    private val deepSeekService: DeepSeekService = DeepSeekService(),
    private val documentSearcher: DocumentSearcher = DocumentSearcher(context),
    private val relevanceFilter: RelevanceFilter = RelevanceFilter()
) {
    
    companion object {
        private const val TAG = "RAGTEST"
        private const val DEFAULT_TOP_K = 3 // Количество релевантных чанков для извлечения
    }
    
    /**
     * Генерирует ответ с использованием RAG
     * @param question Вопрос пользователя
     * @param topK Количество релевантных чанков для извлечения
     * @param useFilter Использовать ли фильтр релевантности
     * @param useReranking Использовать ли реранкинг
     * @return Ответ модели с контекстом из документов
     */
    suspend fun generateResponseWithRAG(
        question: String,
        topK: Int = DEFAULT_TOP_K,
        useFilter: Boolean = true,
        useReranking: Boolean = false
    ): RAGResponse = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        
        try {
            // Шаг 1: Поиск релевантных чанков (берем больше, чтобы после фильтрации осталось достаточно)
            val initialTopK = if (useFilter) topK * 2 else topK
            Log.d(TAG, "🔍 Поиск релевантных чанков для вопроса: \"$question\"")
            var searchResults = documentSearcher.searchSimilarChunks(question, initialTopK)
            
            // Шаг 2: Фильтрация и/или реранкинг результатов
            if (useFilter || useReranking) {
                if (useReranking && useFilter) {
                    searchResults = relevanceFilter.filterAndRerank(searchResults)
                } else if (useFilter) {
                    searchResults = relevanceFilter.filterResults(searchResults)
                } else if (useReranking) {
                    searchResults = relevanceFilter.rerankResults(searchResults)
                }
                // Ограничиваем до topK после фильтрации
                searchResults = searchResults.take(topK)
            }
            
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
            if (useFilter) {
                Log.d(TAG, "🔍 Фильтр релевантности: порог = ${relevanceFilter.getThreshold()}")
            }
            
            // Шаг 3: Получение информации о документах для чанков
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
            
            // Шаг 4: Формирование промпта с контекстом
            val contextText = buildContextPrompt(chunksWithContext)
            val enhancedPrompt = buildEnhancedPrompt(question, contextText)
            
            Log.d(TAG, "📝 Сформирован промпт с контекстом (${enhancedPrompt.length} символов)")
            
            // Шаг 5: Запрос к LLM с контекстом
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
    
    /**
     * Сравнивает качество ответов с фильтром и без фильтра
     * @param question Вопрос для тестирования
     * @param topK Количество релевантных чанков
     * @return Результат сравнения
     */
    suspend fun compareWithAndWithoutFilter(
        question: String,
        topK: Int = DEFAULT_TOP_K
    ): RAGComparisonResult = withContext(Dispatchers.IO) {
        Log.d(TAG, "📊 Начало сравнения качества ответов с фильтром и без")
        
        // Ответ без фильтра
        val withoutFilter = generateResponseWithRAG(
            question = question,
            topK = topK,
            useFilter = false,
            useReranking = false
        )
        
        // Ответ с фильтром
        val withFilter = generateResponseWithRAG(
            question = question,
            topK = topK,
            useFilter = true,
            useReranking = false
        )
        
        // Ответ с фильтром и реранкингом
        val withFilterAndRerank = generateResponseWithRAG(
            question = question,
            topK = topK,
            useFilter = true,
            useReranking = true
        )
        
        val comparison = RAGComparisonResult(
            question = question,
            withoutFilter = withoutFilter,
            withFilter = withFilter,
            withFilterAndRerank = withFilterAndRerank,
            filterThreshold = relevanceFilter.getThreshold()
        )
        
        Log.d(TAG, "📊 Сравнение завершено:")
        Log.d(TAG, "   Без фильтра: ${withoutFilter.retrievedChunks.size} чанков, время: ${withoutFilter.totalTime}ms")
        Log.d(TAG, "   С фильтром: ${withFilter.retrievedChunks.size} чанков, время: ${withFilter.totalTime}ms")
        Log.d(TAG, "   С фильтром и реранкингом: ${withFilterAndRerank.retrievedChunks.size} чанков, время: ${withFilterAndRerank.totalTime}ms")
        
        comparison
    }
    
    /**
     * Устанавливает порог отсечения для фильтра релевантности
     */
    fun setFilterThreshold(threshold: Float) {
        relevanceFilter.setThreshold(threshold)
    }
    
    /**
     * Получает текущий порог отсечения
     */
    fun getFilterThreshold(): Float = relevanceFilter.getThreshold()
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

/**
 * Результат сравнения качества ответов с фильтром и без
 */
data class RAGComparisonResult(
    val question: String,
    val withoutFilter: RAGResponse,
    val withFilter: RAGResponse,
    val withFilterAndRerank: RAGResponse,
    val filterThreshold: Float
) {
    /**
     * Получает статистику сравнения в виде строки
     */
    fun getComparisonStats(): String {
        return buildString {
            appendLine("📊 Сравнение качества RAG ответов")
            appendLine("Вопрос: \"$question\"")
            appendLine("Порог фильтра: $filterThreshold")
            appendLine()
            appendLine("1️⃣ БЕЗ ФИЛЬТРА:")
            appendLine("   Чанков: ${withoutFilter.retrievedChunks.size}")
            appendLine("   Время поиска: ${withoutFilter.searchTime}ms")
            appendLine("   Общее время: ${withoutFilter.totalTime}ms")
            if (withoutFilter.retrievedChunks.isNotEmpty()) {
                val avgSim = withoutFilter.retrievedChunks.map { it.similarity }.average()
                appendLine("   Средняя релевантность: ${String.format("%.3f", avgSim)}")
            }
            appendLine()
            appendLine("2️⃣ С ФИЛЬТРОМ:")
            appendLine("   Чанков: ${withFilter.retrievedChunks.size}")
            appendLine("   Время поиска: ${withFilter.searchTime}ms")
            appendLine("   Общее время: ${withFilter.totalTime}ms")
            if (withFilter.retrievedChunks.isNotEmpty()) {
                val avgSim = withFilter.retrievedChunks.map { it.similarity }.average()
                appendLine("   Средняя релевантность: ${String.format("%.3f", avgSim)}")
            }
            appendLine()
            appendLine("3️⃣ С ФИЛЬТРОМ И РЕРАНКИНГОМ:")
            appendLine("   Чанков: ${withFilterAndRerank.retrievedChunks.size}")
            appendLine("   Время поиска: ${withFilterAndRerank.searchTime}ms")
            appendLine("   Общее время: ${withFilterAndRerank.totalTime}ms")
            if (withFilterAndRerank.retrievedChunks.isNotEmpty()) {
                val avgSim = withFilterAndRerank.retrievedChunks.map { it.similarity }.average()
                appendLine("   Средняя релевантность: ${String.format("%.3f", avgSim)}")
            }
        }
    }
}


