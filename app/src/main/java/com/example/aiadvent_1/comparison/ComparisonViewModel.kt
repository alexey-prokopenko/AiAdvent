package com.example.aiadvent_1.comparison

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.aiadvent_1.ChatMessage
import com.example.aiadvent_1.DeepSeekService
import com.example.aiadvent_1.rag.RAGService
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel для сравнения ответов RAG без фильтра и с фильтром релевантности
 */
class ComparisonViewModel(application: Application) : AndroidViewModel(application) {
    
    private val deepSeekService = DeepSeekService()
    private val ragService = RAGService(getApplication(), deepSeekService)
    
    // Сообщения для чата без фильтра
    private val _noFilterMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val noFilterMessages: StateFlow<List<ChatMessage>> = _noFilterMessages.asStateFlow()
    
    // Сообщения для чата с фильтром
    private val _withFilterMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val withFilterMessages: StateFlow<List<ChatMessage>> = _withFilterMessages.asStateFlow()
    
    // Состояние загрузки
    private val _isNoFilterLoading = MutableStateFlow(false)
    val isNoFilterLoading: StateFlow<Boolean> = _isNoFilterLoading.asStateFlow()
    
    private val _isWithFilterLoading = MutableStateFlow(false)
    val isWithFilterLoading: StateFlow<Boolean> = _isWithFilterLoading.asStateFlow()
    
    // Порог фильтра (по умолчанию очень строгий для максимальной видимости разницы)
    private val _filterThreshold = MutableStateFlow(0.55f)
    val filterThreshold: StateFlow<Float> = _filterThreshold.asStateFlow()
    
    // Результаты сравнения
    private val _comparisonResult = MutableStateFlow<FilterComparisonResult?>(null)
    val comparisonResult: StateFlow<FilterComparisonResult?> = _comparisonResult.asStateFlow()
    
    /**
     * Устанавливает порог фильтра релевантности
     */
    fun setFilterThreshold(threshold: Float) {
        _filterThreshold.value = threshold
        ragService.setFilterThreshold(threshold)
    }
    
    /**
     * Отправляет вопрос в оба чата одновременно и сравнивает результаты
     */
    fun sendMessage(question: String) {
        if (question.isBlank()) return
        
        val userMessage = ChatMessage(question, true)
        
        // Добавляем вопрос в оба чата
        _noFilterMessages.value = _noFilterMessages.value + userMessage
        _withFilterMessages.value = _withFilterMessages.value + userMessage
        
        // Устанавливаем состояние загрузки
        _isNoFilterLoading.value = true
        _isWithFilterLoading.value = true
        _comparisonResult.value = null
        
        viewModelScope.launch {
            try {
                // Устанавливаем порог фильтра
                ragService.setFilterThreshold(_filterThreshold.value)
                
                // Запускаем оба запроса параллельно
                // Без фильтра берем намного больше результатов, чтобы показать разницу
                val noFilterDeferred = async {
                    ragService.generateResponseWithRAG(
                        question = question,
                        topK = 12,  // Намного больше результатов без фильтра
                        useFilter = false,
                        useReranking = false
                    )
                }
                
                val withFilterDeferred = async {
                    ragService.generateResponseWithRAG(
                        question = question,
                        topK = 3,  // Только самые релевантные с фильтром
                        useFilter = true,
                        useReranking = false
                    )
                }
                
                // Ждем оба ответа
                val noFilterResponse = noFilterDeferred.await()
                val withFilterResponse = withFilterDeferred.await()
                
                // Формируем ответы с информацией о чанках
                val noFilterStats = buildStatsString(noFilterResponse)
                val withFilterStats = buildStatsString(withFilterResponse)
                
                val noFilterMessageText = "${noFilterResponse.answer}\n\n$noFilterStats"
                val withFilterMessageText = "${withFilterResponse.answer}\n\n$withFilterStats"
                
                val noFilterMessage = ChatMessage(noFilterMessageText, false)
                val withFilterMessage = ChatMessage(withFilterMessageText, false)
                
                _noFilterMessages.value = _noFilterMessages.value + noFilterMessage
                _withFilterMessages.value = _withFilterMessages.value + withFilterMessage
                
                // Анализируем и сравниваем ответы
                val comparison = analyzeFilterComparison(
                    question = question,
                    noFilterAnswer = noFilterResponse.answer,
                    withFilterAnswer = withFilterResponse.answer,
                    noFilterResponse = noFilterResponse,
                    withFilterResponse = withFilterResponse
                )
                
                _comparisonResult.value = comparison
                
            } catch (e: Exception) {
                val errorMessage = ChatMessage("Произошла ошибка: ${e.message}", false)
                _noFilterMessages.value = _noFilterMessages.value + errorMessage
                _withFilterMessages.value = _withFilterMessages.value + errorMessage
            } finally {
                _isNoFilterLoading.value = false
                _isWithFilterLoading.value = false
            }
        }
    }
    
    /**
     * Анализирует и сравнивает ответы без фильтра и с фильтром
     */
    private fun analyzeFilterComparison(
        question: String,
        noFilterAnswer: String,
        withFilterAnswer: String,
        noFilterResponse: com.example.aiadvent_1.rag.RAGResponse,
        withFilterResponse: com.example.aiadvent_1.rag.RAGResponse
    ): FilterComparisonResult {
        val differences = findFilterDifferences(
            noFilterAnswer, 
            withFilterAnswer, 
            noFilterResponse, 
            withFilterResponse
        )
        val filterHelped = analyzeIfFilterHelped(
            noFilterResponse, 
            withFilterResponse, 
            noFilterAnswer, 
            withFilterAnswer
        )
        
        return FilterComparisonResult(
            question = question,
            noFilterAnswer = noFilterAnswer,
            withFilterAnswer = withFilterAnswer,
            filterHelped = filterHelped,
            differences = differences,
            noFilterChunksCount = noFilterResponse.retrievedChunks.size,
            withFilterChunksCount = withFilterResponse.retrievedChunks.size,
            noFilterSearchTime = noFilterResponse.searchTime,
            withFilterSearchTime = withFilterResponse.searchTime,
            noFilterTotalTime = noFilterResponse.totalTime,
            withFilterTotalTime = withFilterResponse.totalTime,
            filterThreshold = _filterThreshold.value
        )
    }
    
    /**
     * Анализирует, помог ли фильтр
     */
    private fun analyzeIfFilterHelped(
        noFilterResponse: com.example.aiadvent_1.rag.RAGResponse,
        withFilterResponse: com.example.aiadvent_1.rag.RAGResponse,
        noFilterAnswer: String,
        withFilterAnswer: String
    ): FilterHelpAnalysis {
        // Если фильтр отсек все результаты
        if (withFilterResponse.retrievedChunks.isEmpty() && noFilterResponse.retrievedChunks.isNotEmpty()) {
            return FilterHelpAnalysis(
                helped = false,
                reason = "Фильтр отсек все результаты, возможно порог слишком высокий"
            )
        }
        
        // Сравниваем среднюю релевантность
        val noFilterAvgSimilarity = if (noFilterResponse.retrievedChunks.isNotEmpty()) {
            noFilterResponse.retrievedChunks.map { it.similarity }.average()
        } else 0.0
        
        val withFilterAvgSimilarity = if (withFilterResponse.retrievedChunks.isNotEmpty()) {
            withFilterResponse.retrievedChunks.map { it.similarity }.average()
        } else 0.0
        
        if (withFilterAvgSimilarity > noFilterAvgSimilarity * 1.1) {
            return FilterHelpAnalysis(
                helped = true,
                reason = "Фильтр повысил среднюю релевантность с ${String.format("%.3f", noFilterAvgSimilarity)} до ${String.format("%.3f", withFilterAvgSimilarity)}"
            )
        }
        
        // Проверяем, уменьшилось ли количество нерелевантных результатов
        val filteredCount = noFilterResponse.retrievedChunks.size - withFilterResponse.retrievedChunks.size
        if (filteredCount > 0 && withFilterResponse.retrievedChunks.isNotEmpty()) {
            return FilterHelpAnalysis(
                helped = true,
                reason = "Фильтр отсек $filteredCount нерелевантных результатов, оставив только релевантные"
            )
        }
        
        return FilterHelpAnalysis(
            helped = false,
            reason = "Фильтр не показал значительного улучшения"
        )
    }
    
    /**
     * Находит ключевые различия между ответами с фильтром и без
     */
    private fun findFilterDifferences(
        noFilterAnswer: String,
        withFilterAnswer: String,
        noFilterResponse: com.example.aiadvent_1.rag.RAGResponse,
        withFilterResponse: com.example.aiadvent_1.rag.RAGResponse
    ): List<String> {
        val differences = mutableListOf<String>()
        
        // Количество чанков
        val chunksDiff = noFilterResponse.retrievedChunks.size - withFilterResponse.retrievedChunks.size
        if (chunksDiff > 0) {
            differences.add("Чанков: без фильтра (${noFilterResponse.retrievedChunks.size}) vs с фильтром (${withFilterResponse.retrievedChunks.size}), отсечено: $chunksDiff")
        }
        
        // Средняя релевантность
        val noFilterAvg = if (noFilterResponse.retrievedChunks.isNotEmpty()) {
            noFilterResponse.retrievedChunks.map { it.similarity }.average()
        } else 0.0
        val withFilterAvg = if (withFilterResponse.retrievedChunks.isNotEmpty()) {
            withFilterResponse.retrievedChunks.map { it.similarity }.average()
        } else 0.0
        
        if (withFilterAvg > noFilterAvg) {
            differences.add("Средняя релевантность: без фильтра ${String.format("%.3f", noFilterAvg)} → с фильтром ${String.format("%.3f", withFilterAvg)}")
        }
        
        // Время выполнения
        if (noFilterResponse.totalTime != withFilterResponse.totalTime) {
            differences.add("Время: без фильтра ${noFilterResponse.totalTime}ms vs с фильтром ${withFilterResponse.totalTime}ms")
        }
        
        // Длина ответа
        if (noFilterAnswer.length != withFilterAnswer.length) {
            differences.add("Длина ответа: без фильтра ${noFilterAnswer.length} символов vs с фильтром ${withFilterAnswer.length} символов")
        }
        
        return differences
    }
    
    /**
     * Формирует строку со статистикой по чанкам
     */
    private fun buildStatsString(response: com.example.aiadvent_1.rag.RAGResponse): String {
        val chunksCount = response.retrievedChunks.size
        if (chunksCount == 0) {
            return "📊 Статистика: Чанков не найдено"
        }
        
        val avgSimilarity = response.retrievedChunks.map { it.similarity }.average()
        val minSimilarity = response.retrievedChunks.minOfOrNull { it.similarity } ?: 0f
        val maxSimilarity = response.retrievedChunks.maxOfOrNull { it.similarity } ?: 0f
        
        // Показываем источники документов
        val documentSources = response.retrievedChunks
            .groupBy { it.documentTitle }
            .map { (title, chunks) -> "$title (${chunks.size})" }
            .joinToString(", ")
        
        return buildString {
            appendLine("📊 Статистика:")
            appendLine("   Чанков: $chunksCount")
            appendLine("   Релевантность: min=${String.format("%.3f", minSimilarity)}, max=${String.format("%.3f", maxSimilarity)}, avg=${String.format("%.3f", avgSimilarity)}")
            if (documentSources.isNotEmpty()) {
                appendLine("   Источники: $documentSources")
            }
            appendLine("   Время: ${response.searchTime}ms поиск, ${response.totalTime}ms всего")
        }
    }
    
    /**
     * Простой расчет схожести строк (на основе общих слов)
     */
    private fun calculateSimilarity(str1: String, str2: String): Double {
        val words1 = str1.lowercase().split(Regex("\\s+")).toSet()
        val words2 = str2.lowercase().split(Regex("\\s+")).toSet()
        
        val intersection = words1.intersect(words2).size
        val union = words1.union(words2).size
        
        return if (union == 0) 0.0 else intersection.toDouble() / union
    }
    
    /**
     * Очищает оба чата
     */
    fun clearChats() {
        _noFilterMessages.value = emptyList()
        _withFilterMessages.value = emptyList()
        _comparisonResult.value = null
    }
}

/**
 * Результат сравнения ответов с фильтром и без
 */
data class FilterComparisonResult(
    val question: String,
    val noFilterAnswer: String,
    val withFilterAnswer: String,
    val filterHelped: FilterHelpAnalysis,
    val differences: List<String>,
    val noFilterChunksCount: Int,
    val withFilterChunksCount: Int,
    val noFilterSearchTime: Long,
    val withFilterSearchTime: Long,
    val noFilterTotalTime: Long,
    val withFilterTotalTime: Long,
    val filterThreshold: Float
)

/**
 * Анализ того, помог ли фильтр
 */
data class FilterHelpAnalysis(
    val helped: Boolean,
    val reason: String
)

