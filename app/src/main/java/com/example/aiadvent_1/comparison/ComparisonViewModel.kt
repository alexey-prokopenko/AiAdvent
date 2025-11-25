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
 * ViewModel для сравнения ответов с RAG и без RAG
 */
class ComparisonViewModel(application: Application) : AndroidViewModel(application) {
    
    private val deepSeekService = DeepSeekService()
    private val ragService = RAGService(getApplication(), deepSeekService)
    
    // Сообщения для чата с RAG
    private val _ragMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val ragMessages: StateFlow<List<ChatMessage>> = _ragMessages.asStateFlow()
    
    // Сообщения для чата без RAG
    private val _noRagMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val noRagMessages: StateFlow<List<ChatMessage>> = _noRagMessages.asStateFlow()
    
    // Состояние загрузки
    private val _isRagLoading = MutableStateFlow(false)
    val isRagLoading: StateFlow<Boolean> = _isRagLoading.asStateFlow()
    
    private val _isNoRagLoading = MutableStateFlow(false)
    val isNoRagLoading: StateFlow<Boolean> = _isNoRagLoading.asStateFlow()
    
    // Результаты сравнения
    private val _comparisonResult = MutableStateFlow<ComparisonResult?>(null)
    val comparisonResult: StateFlow<ComparisonResult?> = _comparisonResult.asStateFlow()
    
    /**
     * Отправляет вопрос в оба чата одновременно и сравнивает результаты
     */
    fun sendMessage(question: String) {
        if (question.isBlank()) return
        
        val userMessage = ChatMessage(question, true)
        
        // Добавляем вопрос в оба чата
        _ragMessages.value = _ragMessages.value + userMessage
        _noRagMessages.value = _noRagMessages.value + userMessage
        
        // Устанавливаем состояние загрузки
        _isRagLoading.value = true
        _isNoRagLoading.value = true
        _comparisonResult.value = null
        
        viewModelScope.launch {
            try {
                // Запускаем оба запроса параллельно
                val ragDeferred = async {
                    ragService.generateResponseWithRAG(question)
                }
                
                val noRagDeferred = async {
                    deepSeekService.generateResponse(question)
                }
                
                // Ждем оба ответа
                val ragResponse = ragDeferred.await()
                val noRagResponse = noRagDeferred.await()
                
                // Добавляем ответы в соответствующие чаты
                val ragMessage = ChatMessage(ragResponse.answer, false)
                val noRagMessage = ChatMessage(noRagResponse, false)
                
                _ragMessages.value = _ragMessages.value + ragMessage
                _noRagMessages.value = _noRagMessages.value + noRagMessage
                
                // Анализируем и сравниваем ответы
                val comparison = analyzeComparison(
                    question = question,
                    ragAnswer = ragResponse.answer,
                    noRagAnswer = noRagResponse,
                    ragResponse = ragResponse
                )
                
                _comparisonResult.value = comparison
                
            } catch (e: Exception) {
                val errorMessage = ChatMessage("Произошла ошибка: ${e.message}", false)
                _ragMessages.value = _ragMessages.value + errorMessage
                _noRagMessages.value = _noRagMessages.value + errorMessage
            } finally {
                _isRagLoading.value = false
                _isNoRagLoading.value = false
            }
        }
    }
    
    /**
     * Анализирует и сравнивает ответы с RAG и без RAG
     */
    private fun analyzeComparison(
        question: String,
        ragAnswer: String,
        noRagAnswer: String,
        ragResponse: com.example.aiadvent_1.rag.RAGResponse
    ): ComparisonResult {
        val ragHelped = analyzeIfRAGHelped(question, ragAnswer, noRagAnswer, ragResponse)
        val differences = findKeyDifferences(ragAnswer, noRagAnswer)
        
        return ComparisonResult(
            question = question,
            ragAnswer = ragAnswer,
            noRagAnswer = noRagAnswer,
            ragHelped = ragHelped,
            differences = differences,
            retrievedChunksCount = ragResponse.retrievedChunks.size,
            searchTime = ragResponse.searchTime,
            totalTime = ragResponse.totalTime
        )
    }
    
    /**
     * Анализирует, помог ли RAG в данном случае
     */
    private fun analyzeIfRAGHelped(
        question: String,
        ragAnswer: String,
        noRagAnswer: String,
        ragResponse: com.example.aiadvent_1.rag.RAGResponse
    ): RAGHelpAnalysis {
        // Если не было найдено релевантных чанков, RAG не помог
        if (ragResponse.retrievedChunks.isEmpty()) {
            return RAGHelpAnalysis(
                helped = false,
                reason = "Релевантные чанки не найдены в индексе документов"
            )
        }
        
        // Проверяем, содержит ли RAG-ответ информацию из документов
        val hasDocumentInfo = ragResponse.retrievedChunks.any { chunk ->
            ragAnswer.contains(chunk.text.take(50), ignoreCase = true) ||
            ragAnswer.contains(chunk.documentTitle, ignoreCase = true)
        }
        
        if (!hasDocumentInfo) {
            return RAGHelpAnalysis(
                helped = false,
                reason = "RAG-ответ не использует информацию из найденных документов"
            )
        }
        
        // Сравниваем длину и детализацию ответов
        val ragLength = ragAnswer.length
        val noRagLength = noRagAnswer.length
        
        // Проверяем, есть ли специфическая информация в RAG-ответе
        val ragHasSpecificInfo = ragLength > noRagLength * 1.2 || 
                                 ragAnswer.contains("документ", ignoreCase = true) ||
                                 ragAnswer.contains("источник", ignoreCase = true)
        
        if (ragHasSpecificInfo) {
            return RAGHelpAnalysis(
                helped = true,
                reason = "RAG-ответ содержит более детальную информацию из документов"
            )
        }
        
        // Если ответы похожи, возможно RAG не сильно помог
        val similarity = calculateSimilarity(ragAnswer, noRagAnswer)
        if (similarity > 0.8) {
            return RAGHelpAnalysis(
                helped = false,
                reason = "Ответы очень похожи, RAG не добавил значимой информации"
            )
        }
        
        return RAGHelpAnalysis(
            helped = true,
            reason = "RAG-ответ отличается от обычного и использует контекст из документов"
        )
    }
    
    /**
     * Находит ключевые различия между ответами
     */
    private fun findKeyDifferences(ragAnswer: String, noRagAnswer: String): List<String> {
        val differences = mutableListOf<String>()
        
        // Простое сравнение длины
        if (ragAnswer.length != noRagAnswer.length) {
            differences.add("Длина ответа: RAG (${ragAnswer.length} символов) vs без RAG (${noRagAnswer.length} символов)")
        }
        
        // Проверка на упоминание документов
        if (ragAnswer.contains("документ", ignoreCase = true) && 
            !noRagAnswer.contains("документ", ignoreCase = true)) {
            differences.add("RAG-ответ ссылается на документы")
        }
        
        // Проверка на конкретные детали
        val ragWords = ragAnswer.split(Regex("\\s+")).size
        val noRagWords = noRagAnswer.split(Regex("\\s+")).size
        if (ragWords > noRagWords * 1.3) {
            differences.add("RAG-ответ более детальный (${ragWords} слов vs ${noRagWords} слов)")
        }
        
        return differences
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
        _ragMessages.value = emptyList()
        _noRagMessages.value = emptyList()
        _comparisonResult.value = null
    }
}

/**
 * Результат сравнения ответов
 */
data class ComparisonResult(
    val question: String,
    val ragAnswer: String,
    val noRagAnswer: String,
    val ragHelped: RAGHelpAnalysis,
    val differences: List<String>,
    val retrievedChunksCount: Int,
    val searchTime: Long,
    val totalTime: Long
)

/**
 * Анализ того, помог ли RAG
 */
data class RAGHelpAnalysis(
    val helped: Boolean,
    val reason: String
)

