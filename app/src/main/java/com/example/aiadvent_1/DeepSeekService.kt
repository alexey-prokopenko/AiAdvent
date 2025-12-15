package com.example.aiadvent_1

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit
import android.util.Log

interface DeepSeekApi {
    @POST("v1/chat/completions")
    suspend fun createChatCompletion(
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String,
        @Body request: ChatCompletionRequest
    ): ChatCompletionResponse
}

class DeepSeekService(private val userProfile: UserProfile? = null) {
    private val apiKey = "sk-6cf38ad6d447491a91dd431618a5e150"
    private val baseUrl = "https://api.deepseek.com/"
    private val model = "deepseek-chat"
    
    // Базовый системный промпт
    private val baseSystemPrompt = """
        Ты - полезный ассистент. Отвечай на вопросы пользователя дружелюбно и информативно.
    """.trimIndent()
    
    // Формирование персонализированного системного промпта
    private fun buildPersonalizedSystemPrompt(): String {
        if (userProfile == null) {
            Log.d("DeepSeekService", "Профиль пользователя не загружен, используется базовый промпт")
            return baseSystemPrompt
        }
        
        val profile = userProfile
        val sb = StringBuilder()
        sb.append(baseSystemPrompt)
        sb.append("\n\n")
        sb.append("Информация о пользователе:\n")
        sb.append("- Имя: ${profile.name}\n")
        
        if (profile.habits.isNotEmpty()) {
            sb.append("- Привычки: ${profile.habits.joinToString(", ")}\n")
        }
        
        sb.append("- Распорядок дня: просыпается в ${profile.dailyRoutine.wakeUpTime}, работает ${profile.dailyRoutine.workHours}, ложится спать в ${profile.dailyRoutine.bedtime}\n")
        
        if (profile.interests.isNotEmpty()) {
            sb.append("- Интересы: ${profile.interests.joinToString(", ")}\n")
        }
        
        sb.append("- Стиль общения: ${profile.preferences.communicationStyle}\n")
        sb.append("- Предпочитаемая длина ответов: ${profile.preferences.responseLength}\n")
        
        sb.append("\n")
        sb.append("Учитывай эту информацию при общении с пользователем. Адаптируй свои ответы под его интересы, привычки и предпочтения.")
        
        val personalizedPrompt = sb.toString()
        Log.d("DeepSeekService", "Персонализированный system prompt создан для пользователя: ${profile.name}")
        Log.d("DeepSeekService", "System prompt (первые 200 символов): ${personalizedPrompt.take(200)}...")
        
        return personalizedPrompt
    }
    
    private val systemPrompt: String
        get() = buildPersonalizedSystemPrompt()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(50, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()
    
    private val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    private val api = retrofit.create(DeepSeekApi::class.java)
    
    suspend fun generateResponse(userMessage: String): String {
        return withContext(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            try {
                // Формируем список сообщений для API - только системный промпт и текущее сообщение пользователя
                val apiMessages = listOf(
                    ChatMessageRequest(role = "system", content = systemPrompt),
                    ChatMessageRequest(role = "user", content = userMessage)
                )
                
                val request = ChatCompletionRequest(
                    model = model,
                    messages = apiMessages,
                    max_tokens = 2000
                )
                
                val response = api.createChatCompletion(
                    authorization = "Bearer $apiKey",
                    contentType = "application/json",
                    request = request
                )
                
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                val responseTimeSeconds = responseTime / 1000.0
                
                val content = response.choices.firstOrNull()?.message?.content
                    ?: "Извините, не удалось получить ответ."
                
                // Извлекаем информацию о токенах
                val usage = response.usage
                val promptTokens = usage?.prompt_tokens ?: 0
                val completionTokens = usage?.completion_tokens ?: 0
                val totalTokens = usage?.total_tokens ?: (promptTokens + completionTokens)
                
                // Логируем время ответа и токены
                Log.d("DeepSeekService", "Время ответа модели: ${responseTime}ms (${String.format("%.2f", responseTimeSeconds)}s)")
                Log.d("DeepSeekService", "Токены - Входные: $promptTokens, Выходные: $completionTokens, Всего: $totalTokens")
                
                // Формируем строку с информацией о токенах
                val tokensInfo = if (totalTokens > 0) {
                    "🔢 Токены: входные $promptTokens, выходные $completionTokens, всего $totalTokens"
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
                Log.e("DeepSeekService", "Ошибка HTTP ${e.code()} за ${responseTime}ms: $errorMessage")
                "Произошла ошибка HTTP ${e.code()}: $errorMessage"
            } catch (e: Exception) {
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                Log.e("DeepSeekService", "Ошибка за ${responseTime}ms: ${e.message}")
                "Произошла ошибка: ${e.message}"
            }
        }
    }
}

