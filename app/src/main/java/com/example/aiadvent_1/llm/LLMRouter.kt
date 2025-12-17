package com.example.aiadvent_1.llm

import android.util.Log
import com.example.aiadvent_1.models.*

enum class LLMProvider {
    DEEPSEEK,
    OLLAMA
}

class LLMRouter(
    private val deepSeekService: DeepSeekService,
    private val ollamaService: OllamaService
) {
    /**
     * Отправляет сообщение выбранному LLM провайдеру
     * 
     * @param provider Провайдер LLM (DeepSeek или Ollama)
     * @param messages История сообщений
     * @param tools Список доступных инструментов (только для DeepSeek)
     * @param systemPrompt Системный промпт для инициализации контекста
     * @param autoFallback Автоматически переключаться на Ollama при ошибке DeepSeek
     * @return Result с ответом от LLM
     */
    suspend fun sendMessage(
        provider: LLMProvider,
        messages: List<ChatMessageRequest>,
        tools: List<Tool>? = null,
        systemPrompt: String? = null,
        autoFallback: Boolean = true
    ): Result<ChatCompletionResponse> {
        Log.d("LLMRouter", "Sending message to $provider")
        
        return when (provider) {
            LLMProvider.DEEPSEEK -> {
                val result = deepSeekService.sendMessage(messages, tools, systemPrompt)
                
                // Если DeepSeek недоступен и включен автофолбэк, пробуем Ollama
                if (result.isFailure && autoFallback) {
                    Log.w("LLMRouter", "DeepSeek failed, falling back to Ollama")
                    ollamaService.sendMessage(messages, systemPrompt)
                } else {
                    result
                }
            }
            LLMProvider.OLLAMA -> {
                if (tools != null) {
                    Log.w("LLMRouter", "Ollama doesn't support tools, ignoring tools parameter")
                }
                ollamaService.sendMessage(messages, systemPrompt)
            }
        }
    }
    
    /**
     * Проверяет доступность провайдера
     */
    suspend fun checkProviderAvailability(provider: LLMProvider): Boolean {
        return try {
            val testMessages = listOf(
                ChatMessageRequest(role = "user", content = "test")
            )
            val result = when (provider) {
                LLMProvider.DEEPSEEK -> deepSeekService.sendMessage(testMessages)
                LLMProvider.OLLAMA -> ollamaService.sendMessage(testMessages)
            }
            result.isSuccess
        } catch (e: Exception) {
            Log.e("LLMRouter", "Provider $provider is not available: ${e.message}")
            false
        }
    }
    
    /**
     * Получает рекомендованного провайдера на основе доступности и параметров
     */
    suspend fun getRecommendedProvider(requireTools: Boolean = false): LLMProvider {
        // Если нужны инструменты, только DeepSeek их поддерживает
        if (requireTools) {
            return LLMProvider.DEEPSEEK
        }
        
        // Проверяем доступность DeepSeek
        val deepSeekAvailable = checkProviderAvailability(LLMProvider.DEEPSEEK)
        if (deepSeekAvailable) {
            return LLMProvider.DEEPSEEK
        }
        
        // Возвращаем Ollama как запасной вариант
        return LLMProvider.OLLAMA
    }
}
