package com.example.aiadvent_1.rag

import android.content.Context
import android.util.Log
import com.example.aiadvent_1.DeepSeekService
import com.example.aiadvent_1.indexing.DocumentDatabase
import com.example.aiadvent_1.indexing.DocumentSearcher
import com.example.aiadvent_1.indexing.SearchResult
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
        private const val TAG = "RAGService"
        private const val DEFAULT_TOP_K = 3
        private const val MIN_DOCUMENTS_FOR_DIVERSITY = 2
        private const val INITIAL_TOP_K_MULTIPLIER_WITH_FILTER = 4
        private const val INITIAL_TOP_K_MULTIPLIER_WITHOUT_FILTER = 10
        private const val MIN_INITIAL_TOP_K = 20
        private const val SIMILARITY_THRESHOLD_FOR_DISPLAY = 0.5f
    }
    
    private val database by lazy { DocumentDatabase.getDatabase(context) }
    private val dao by lazy { database.documentDao() }
    
    /**
     * Генерирует ответ с использованием RAG
     */
    suspend fun generateResponseWithRAG(
        question: String,
        topK: Int = DEFAULT_TOP_K,
        useFilter: Boolean = true,
        useReranking: Boolean = false
    ): RAGResponse = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        
        try {
            // Шаг 1: Поиск релевантных чанков
            val searchResults = searchRelevantChunks(question, topK, useFilter)
            
            if (searchResults.isEmpty()) {
                return@withContext createFallbackResponse(question, startTime)
            }
            
            val searchTime = System.currentTimeMillis() - startTime
            
            // Шаг 2: Фильтрация и реранкинг
            val filteredResults = applyFilteringAndReranking(searchResults, topK, useFilter, useReranking)
            
            // Шаг 3: Диверсификация источников
            val diversifiedResults = diversifySourcesIfNeeded(filteredResults, topK)
            
            // Шаг 4: Получение информации о документах
            val chunksWithContext = buildRetrievedChunks(diversifiedResults)
            logRetrievedChunks(chunksWithContext)
            
            // Шаг 5: Формирование и отправка промпта
            val enhancedPrompt = buildEnhancedPrompt(question, chunksWithContext)
            val llmStartTime = System.currentTimeMillis()
            var answer = deepSeekService.generateResponse(enhancedPrompt)
            
            // Шаг 6: Постобработка - гарантируем наличие ссылок на источники
            answer = ensureSourcesInAnswer(answer, chunksWithContext)
            
            val totalTime = System.currentTimeMillis() - startTime
            val llmTime = System.currentTimeMillis() - llmStartTime
            
            Log.d(TAG, "✅ RAG ответ получен за ${totalTime}ms (поиск: ${searchTime}ms, LLM: ${llmTime}ms)")
            
            RAGResponse(
                answer = answer,
                retrievedChunks = chunksWithContext,
                searchTime = searchTime,
                totalTime = totalTime
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ Ошибка при генерации RAG ответа", e)
            createErrorResponse(question, e, startTime)
        }
    }
    
    private suspend fun searchRelevantChunks(
        question: String,
        topK: Int,
        useFilter: Boolean
    ): List<SearchResult> {
        val initialTopK = calculateInitialTopK(topK, useFilter)
        Log.d(TAG, "🔍 Поиск релевантных чанков (initialTopK=$initialTopK, topK=$topK)")
        
        return documentSearcher.searchSimilarChunksWithDiversity(
            query = question,
            topK = initialTopK,
            minDocuments = MIN_DOCUMENTS_FOR_DIVERSITY
        )
    }
    
    private fun calculateInitialTopK(topK: Int, useFilter: Boolean): Int {
        return if (useFilter) {
            topK * INITIAL_TOP_K_MULTIPLIER_WITH_FILTER
        } else {
            maxOf(topK * INITIAL_TOP_K_MULTIPLIER_WITHOUT_FILTER, MIN_INITIAL_TOP_K)
        }
    }
    
    private fun applyFilteringAndReranking(
        results: List<SearchResult>,
        topK: Int,
        useFilter: Boolean,
        useReranking: Boolean
    ): List<SearchResult> {
        if (!useFilter && !useReranking) return results.take(topK)
        
        val filtered = when {
            useReranking && useFilter -> relevanceFilter.filterAndRerank(results)
            useFilter -> relevanceFilter.filterResults(results)
            else -> relevanceFilter.rerankResults(results)
        }
        
        return filtered.take(topK)
    }
    
    private suspend fun diversifySourcesIfNeeded(
        results: List<SearchResult>,
        topK: Int
    ): List<SearchResult> {
        val uniqueDocsCount = results.map { it.documentId }.distinct().size
        
        return if (uniqueDocsCount < MIN_DOCUMENTS_FOR_DIVERSITY && results.size >= topK) {
            Log.d(TAG, "🔄 Применяем дополнительную диверсификацию")
            diversifySources(results, topK)
        } else {
            results
        }
    }
    
    private suspend fun buildRetrievedChunks(results: List<SearchResult>): List<RetrievedChunk> {
        return results.map { result ->
            val document = dao.getDocumentById(result.documentId)
            RetrievedChunk(
                text = result.chunk.text,
                documentTitle = document?.title ?: "Неизвестный документ",
                similarity = result.similarity,
                documentId = result.documentId
            )
        }
    }
    
    private fun logRetrievedChunks(chunks: List<RetrievedChunk>) {
        val uniqueDocuments = chunks.groupBy { it.documentTitle }
        Log.d(TAG, "📚 Найдено ${uniqueDocuments.size} уникальных документов")
        uniqueDocuments.forEach { (title, chunksFromDoc) ->
            Log.d(TAG, "   - $title: ${chunksFromDoc.size} чанков")
        }
    }
    
    private suspend fun diversifySources(
        results: List<SearchResult>,
        topK: Int
    ): List<SearchResult> {
        if (results.isEmpty() || topK <= 1) return results.take(topK)
        
        val resultsByDocument = results.groupBy { it.documentId }
        val uniqueDocuments = resultsByDocument.keys.toList()
        
        if (uniqueDocuments.size == 1) {
            return results.take(topK)
        }
        
        val diversified = mutableListOf<SearchResult>()
        val usedChunkIds = mutableSetOf<String>()
        
        // Сортируем документы по максимальной релевантности
        val documentsByMaxSimilarity = uniqueDocuments.sortedByDescending { docId ->
            resultsByDocument[docId]?.maxOfOrNull { it.similarity } ?: 0f
        }
        
        // Берем по одному лучшему чанку из каждого документа
        var remainingSlots = topK
        for (docId in documentsByMaxSimilarity) {
            if (remainingSlots <= 0) break
            
            val bestChunk = resultsByDocument[docId]
                ?.filter { it.chunk.id !in usedChunkIds }
                ?.maxByOrNull { it.similarity }
                ?: continue
            
            diversified.add(bestChunk)
            usedChunkIds.add(bestChunk.chunk.id)
            remainingSlots--
        }
        
        // Если остались слоты, добавляем следующие лучшие чанки
        if (remainingSlots > 0) {
            val remainingResults = results
                .filter { it.chunk.id !in usedChunkIds }
                .sortedByDescending { it.similarity }
                .take(remainingSlots)
            diversified.addAll(remainingResults)
        }
        
        return diversified.sortedByDescending { it.similarity }
    }
    
    private fun buildContextPrompt(chunks: List<RetrievedChunk>): String {
        if (chunks.isEmpty()) return ""
        
        val documentToNumber = createDocumentNumberMapping(chunks)
        
        return buildString {
            appendLine("Релевантные фрагменты из документов:\n")
            chunks.forEachIndexed { index, chunk ->
                val sourceNumber = documentToNumber[chunk.documentTitle] ?: (index + 1)
                appendLine("--- Фрагмент ${index + 1} [Источник $sourceNumber: \"${chunk.documentTitle}\", сходство: ${String.format("%.2f", chunk.similarity)}] ---")
                appendLine(chunk.text)
                appendLine()
            }
        }
    }
    
    private fun buildEnhancedPrompt(
        question: String,
        chunks: List<RetrievedChunk>
    ): String {
        val context = buildContextPrompt(chunks)
        val sourcesList = createSourcesList(chunks)
        
        return """
            Используй следующую информацию из документов для ответа на вопрос пользователя.
            
            ВАЖНО: Ты ОБЯЗАН включить в свой ответ ссылки на источники. Каждый факт или утверждение, основанное на предоставленных документах, должен быть процитирован с указанием номера источника в квадратных скобках, например [1], [2] и т.д.
            
            $context
            
            Список источников:
            $sourcesList
            
            Вопрос пользователя: $question
            
            ИНСТРУКЦИИ ПО ФОРМАТИРОВАНИЮ ОТВЕТА:
            1. Отвечай на вопрос, опираясь на предоставленный контекст из документов
            2. ОБЯЗАТЕЛЬНО указывай ссылки на источники в квадратных скобках [номер] после каждого факта из документов
            3. Если используешь информацию из нескольких источников, указывай все соответствующие номера: [1, 2]
            4. Если в контексте нет полной информации, можешь дополнить ответ своими знаниями, но обязательно укажи, что это общая информация, а не из предоставленных документов
            5. В конце ответа ОБЯЗАТЕЛЬНО добавь раздел "Источники:" со списком всех использованных источников в формате:
               [1] Название документа 1
               [2] Название документа 2
            6. Если не использовал ни одного источника, укажи это явно
            
            Начни свой ответ:
        """.trimIndent()
    }
    
    private fun createDocumentNumberMapping(chunks: List<RetrievedChunk>): Map<String, Int> {
        return chunks.map { it.documentTitle }
            .distinct()
            .mapIndexed { index, title -> title to (index + 1) }
            .toMap()
    }
    
    private fun createSourcesList(chunks: List<RetrievedChunk>): String {
        return chunks.map { it.documentTitle }
            .distinct()
            .mapIndexed { index, title -> "[${index + 1}] $title" }
            .joinToString("\n")
    }
    
    private fun ensureSourcesInAnswer(
        answer: String,
        chunks: List<RetrievedChunk>
    ): String {
        if (chunks.isEmpty()) return answer
        
        val hasSourceReferences = Regex("\\[\\d+\\]").containsMatchIn(answer)
        val hasSourcesSection = answer.contains(
            Regex("(?i)(источники|sources|ссылки)", RegexOption.IGNORE_CASE)
        )
        
        if (hasSourceReferences && hasSourcesSection) {
            return answer
        }
        
        val sourcesSection = buildSourcesSection(chunks)
        
        if (hasSourceReferences && !hasSourcesSection) {
            return "$answer\n\n$sourcesSection"
        }
        
        // Добавляем ссылки автоматически
        val answerWithRefs = addSourceReferencesToAnswer(answer, chunks)
        return "$answerWithRefs\n\n$sourcesSection"
    }
    
    private fun addSourceReferencesToAnswer(
        answer: String,
        chunks: List<RetrievedChunk>
    ): String {
        val uniqueDocuments = chunks.map { it.documentTitle }.distinct()
        val allSourcesRef = "[${uniqueDocuments.indices.map { it + 1 }.joinToString(", ")}]"
        
        val timeTokenPattern = Regex("⏱.*?🔢.*", RegexOption.DOT_MATCHES_ALL)
        val technicalInfo = timeTokenPattern.find(answer)?.value
        val answerWithoutTech = technicalInfo?.let { answer.replace(it, "").trim() } ?: answer.trim()
        
        val firstSentenceEnd = answerWithoutTech.indexOfAny(charArrayOf('.', '!', '?', '\n'))
        val answerWithRefs = if (firstSentenceEnd > 0 && firstSentenceEnd < answerWithoutTech.length - 1) {
            val beforeRef = answerWithoutTech.substring(0, firstSentenceEnd + 1)
            val afterRef = answerWithoutTech.substring(firstSentenceEnd + 1).trim()
            "$beforeRef $allSourcesRef $afterRef"
        } else {
            "$allSourcesRef $answerWithoutTech"
        }
        
        return technicalInfo?.let { "$answerWithRefs\n\n$it" } ?: answerWithRefs
    }
    
    private fun buildSourcesSection(chunks: List<RetrievedChunk>): String {
        if (chunks.isEmpty()) return ""
        
        val chunksByDocument = chunks.groupBy { it.documentTitle }
        val uniqueDocuments = chunks.map { it.documentTitle }.distinct()
        
        return buildString {
            appendLine("📚 **Источники:**\n")
            uniqueDocuments.forEachIndexed { index, documentTitle ->
                val documentChunks = chunksByDocument[documentTitle] ?: emptyList()
                val maxSimilarity = documentChunks.maxOfOrNull { it.similarity } ?: 0f
                val chunksCount = documentChunks.size
                
                append("[${index + 1}] $documentTitle")
                
                when {
                    chunksCount > 1 -> {
                        append(" ($chunksCount фрагментов")
                        if (maxSimilarity > SIMILARITY_THRESHOLD_FOR_DISPLAY) {
                            append(", релевантность: ${String.format("%.1f%%", maxSimilarity * 100)}")
                        }
                        append(")")
                    }
                    maxSimilarity > SIMILARITY_THRESHOLD_FOR_DISPLAY -> {
                        append(" (релевантность: ${String.format("%.1f%%", maxSimilarity * 100)})")
                    }
                }
                appendLine()
            }
        }.trim()
    }
    
    private suspend fun createFallbackResponse(question: String, startTime: Long): RAGResponse {
        Log.w(TAG, "⚠️ Релевантные чанки не найдены, используем обычный режим")
        val response = deepSeekService.generateResponse(question)
        val totalTime = System.currentTimeMillis() - startTime
        return RAGResponse(
            answer = response,
            retrievedChunks = emptyList(),
            searchTime = totalTime,
            totalTime = totalTime
        )
    }
    
    private suspend fun createErrorResponse(
        question: String,
        error: Exception,
        startTime: Long
    ): RAGResponse {
        val fallbackResponse = deepSeekService.generateResponse(question)
        return RAGResponse(
            answer = "Ошибка при поиске контекста: ${error.message}\n\n$fallbackResponse",
            retrievedChunks = emptyList(),
            searchTime = 0,
            totalTime = System.currentTimeMillis() - startTime
        )
    }
    
    suspend fun compareWithAndWithoutFilter(
        question: String,
        topK: Int = DEFAULT_TOP_K
    ): RAGComparisonResult = withContext(Dispatchers.IO) {
        val withoutFilter = generateResponseWithRAG(question, topK, useFilter = false, useReranking = false)
        val withFilter = generateResponseWithRAG(question, topK, useFilter = true, useReranking = false)
        val withFilterAndRerank = generateResponseWithRAG(question, topK, useFilter = true, useReranking = true)
        
        RAGComparisonResult(
            question = question,
            withoutFilter = withoutFilter,
            withFilter = withFilter,
            withFilterAndRerank = withFilterAndRerank,
            filterThreshold = relevanceFilter.getThreshold()
        )
    }
    
    fun setFilterThreshold(threshold: Float) {
        relevanceFilter.setThreshold(threshold)
    }
    
    fun getFilterThreshold(): Float = relevanceFilter.getThreshold()
}

/**
 * Результат RAG-запроса
 */
data class RAGResponse(
    val answer: String,
    val retrievedChunks: List<RetrievedChunk>,
    val searchTime: Long,
    val totalTime: Long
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
    fun getComparisonStats(): String {
        return buildString {
            appendLine("📊 Сравнение качества RAG ответов")
            appendLine("Вопрос: \"$question\"")
            appendLine("Порог фильтра: $filterThreshold\n")
            
            listOf(
                "1️⃣ БЕЗ ФИЛЬТРА" to withoutFilter,
                "2️⃣ С ФИЛЬТРОМ" to withFilter,
                "3️⃣ С ФИЛЬТРОМ И РЕРАНКИНГОМ" to withFilterAndRerank
            ).forEach { (title, response) ->
                appendLine(title + ":")
                appendLine("   Чанков: ${response.retrievedChunks.size}")
                appendLine("   Время поиска: ${response.searchTime}ms")
                appendLine("   Общее время: ${response.totalTime}ms")
                if (response.retrievedChunks.isNotEmpty()) {
                    val avgSim = response.retrievedChunks.map { it.similarity }.average()
                    appendLine("   Средняя релевантность: ${String.format("%.3f", avgSim)}")
                }
                appendLine()
            }
        }
    }
}
