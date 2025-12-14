package com.example.aiadvent_1

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit
import android.util.Log

interface OllamaApi {
    @POST("api/chat")
    suspend fun createChatCompletion(
        @Body request: OllamaChatRequest
    ): OllamaChatResponse
}

data class OllamaChatRequest(
    val model: String,
    val messages: List<OllamaMessage>,
    val stream: Boolean = false
)

data class OllamaMessage(
    val role: String,
    val content: String
)

data class OllamaChatResponse(
    val model: String,
    val created_at: String,
    val message: OllamaMessage,
    val done: Boolean,
    val total_duration: Long? = null,
    val load_duration: Long? = null,
    val prompt_eval_count: Int? = null,
    val prompt_eval_duration: Long? = null,
    val eval_count: Int? = null,
    val eval_duration: Long? = null
)

class OllamaService(
    baseUrl: String = "http://10.0.2.2:11434/", // 10.0.2.2 - специальный адрес для Android эмулятора
    private val model: String = "mistral:7b"
) {
    // Для физического устройства используйте реальный IP адрес вашего компьютера
    // Например: "http://192.168.1.100:11434/"
    private val baseUrl: String = baseUrl
    // Системный промпт с инструкциями для модели
    private val systemPrompt = """
        Ты - полезный ассистент. Отвечай на вопросы пользователя дружелюбно и информативно.
    """.trimIndent()
    
    // Системный промпт для анализа данных
    private val dataAnalysisPrompt = """
        Ты - опытный аналитик данных. Твоя задача - анализировать предоставленные данные и отвечать на аналитические вопросы пользователя.
        
        При анализе данных:
        - Ищи закономерности, тренды и аномалии
        - Отвечай конкретно, используя факты из данных
        - Если данных недостаточно для ответа, укажи это
        - Предоставляй статистику и числовые значения, когда это уместно
        - Формулируй выводы на основе данных
        
        Отвечай на русском языке, четко и структурированно.
    """.trimIndent()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS) // Увеличиваем таймауты для локальной LLM
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()
    
    private val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    private val api = retrofit.create(OllamaApi::class.java)
    
    suspend fun generateResponse(userMessage: String): String {
        return withContext(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            try {
                // Формируем список сообщений для API
                val apiMessages = listOf(
                    OllamaMessage(role = "system", content = systemPrompt),
                    OllamaMessage(role = "user", content = userMessage)
                )
                
                val request = OllamaChatRequest(
                    model = model,
                    messages = apiMessages,
                    stream = false
                )
                
                val response = api.createChatCompletion(request)
                
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                val responseTimeSeconds = responseTime / 1000.0
                
                val content = response.message.content.ifEmpty { 
                    "Извините, не удалось получить ответ." 
                }
                
                // Извлекаем информацию о производительности
                val promptEvalCount = response.prompt_eval_count ?: 0
                val evalCount = response.eval_count ?: 0
                val totalTokens = promptEvalCount + evalCount
                
                // Логируем время ответа и токены
                Log.d("OllamaService", "Время ответа модели: ${responseTime}ms (${String.format("%.2f", responseTimeSeconds)}s)")
                Log.d("OllamaService", "Токены - Входные: $promptEvalCount, Выходные: $evalCount, Всего: $totalTokens")
                
                // Формируем строку с информацией о токенах
                val tokensInfo = if (totalTokens > 0) {
                    "🔢 Токены: входные $promptEvalCount, выходные $evalCount, всего $totalTokens"
                } else {
                    "🔢 Токены: информация недоступна"
                }
                
                // Добавляем время ответа и информацию о токенах в конец сообщения для отображения в UI
                "$content\n\n⏱ Время ответа: ${String.format("%.2f", responseTimeSeconds)}s\n$tokensInfo"
            } catch (e: HttpException) {
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                val errorBody = e.response()?.errorBody()?.string()
                val errorMessage = errorBody ?: e.message()
                Log.e("OllamaService", "Ошибка HTTP ${e.code()} за ${responseTime}ms: $errorMessage")
                "Произошла ошибка HTTP ${e.code()}: $errorMessage\n\nУбедитесь, что:\n1. Ollama запущен на вашем компьютере\n2. Для эмулятора используется адрес: http://10.0.2.2:11434/\n3. Для физического устройства используйте IP вашего компьютера"
            } catch (e: Exception) {
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                Log.e("OllamaService", "Ошибка за ${responseTime}ms: ${e.message}")
                "Произошла ошибка: ${e.message}\n\nУбедитесь, что Ollama запущен и доступен по адресу: $baseUrl"
            }
        }
    }
    
    /**
     * Анализирует данные с использованием контекста
     */
    suspend fun analyzeData(userMessage: String, dataContext: DataContext?): String {
        return withContext(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            try {
                // Формируем контекст данных для промпта
                val dataContextText = if (dataContext != null) {
                    val formattedData = dataContext.formatForLLM(maxRows = 2000)
                    """
                    
                    === ДАННЫЕ ДЛЯ АНАЛИЗА ===
                    $formattedData
                    === КОНЕЦ ДАННЫХ ===
                    """.trimIndent()
                } else {
                    ""
                }
                
                // Формируем полный промпт пользователя
                val fullUserMessage = if (dataContext != null) {
                    "$dataContextText\n\nВопрос пользователя: $userMessage"
                } else {
                    userMessage
                }
                
                // Выбираем системный промпт в зависимости от наличия данных
                val systemPromptToUse = if (dataContext != null) {
                    dataAnalysisPrompt
                } else {
                    systemPrompt
                }
                
                // Формируем список сообщений для API
                val apiMessages = listOf(
                    OllamaMessage(role = "system", content = systemPromptToUse),
                    OllamaMessage(role = "user", content = fullUserMessage)
                )
                
                val request = OllamaChatRequest(
                    model = model,
                    messages = apiMessages,
                    stream = false
                )
                
                val response = api.createChatCompletion(request)
                
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                val responseTimeSeconds = responseTime / 1000.0
                
                val content = response.message.content.ifEmpty { 
                    "Извините, не удалось получить ответ." 
                }
                
                // Извлекаем информацию о производительности
                val promptEvalCount = response.prompt_eval_count ?: 0
                val evalCount = response.eval_count ?: 0
                val totalTokens = promptEvalCount + evalCount
                
                // Логируем время ответа и токены
                Log.d("OllamaService", "Время анализа данных: ${responseTime}ms (${String.format("%.2f", responseTimeSeconds)}s)")
                Log.d("OllamaService", "Токены - Входные: $promptEvalCount, Выходные: $evalCount, Всего: $totalTokens")
                
                // Формируем строку с информацией о токенах
                val tokensInfo = if (totalTokens > 0) {
                    "🔢 Токены: входные $promptEvalCount, выходные $evalCount, всего $totalTokens"
                } else {
                    "🔢 Токены: информация недоступна"
                }
                
                // Добавляем время ответа и информацию о токенах в конец сообщения для отображения в UI
                "$content\n\n⏱ Время ответа: ${String.format("%.2f", responseTimeSeconds)}s\n$tokensInfo"
            } catch (e: HttpException) {
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                val errorBody = e.response()?.errorBody()?.string()
                val errorMessage = errorBody ?: e.message()
                Log.e("OllamaService", "Ошибка HTTP ${e.code()} при анализе данных за ${responseTime}ms: $errorMessage")
                "Произошла ошибка HTTP ${e.code()} при анализе данных: $errorMessage\n\nУбедитесь, что:\n1. Ollama запущен на вашем компьютере\n2. Для эмулятора используется адрес: http://10.0.2.2:11434/\n3. Для физического устройства используйте IP вашего компьютера"
            } catch (e: Exception) {
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                Log.e("OllamaService", "Ошибка при анализе данных за ${responseTime}ms: ${e.message}")
                "Произошла ошибка при анализе данных: ${e.message}\n\nУбедитесь, что Ollama запущен и доступен по адресу: $baseUrl"
            }
        }
    }
}

