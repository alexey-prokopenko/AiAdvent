package com.example.aiadvent_1.llm

import android.util.Log
import com.example.aiadvent_1.models.*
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

interface DeepSeekApi {
    @POST("v1/chat/completions")
    suspend fun createChatCompletion(
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String,
        @Body request: ChatCompletionRequest
    ): ChatCompletionResponse
}

class DeepSeekService {
    private val apiKey = "sk-6cf38ad6d447491a91dd431618a5e150"
    private val baseUrl = "https://api.deepseek.com/"
    private val model = "deepseek-chat"
    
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
    
    suspend fun sendMessage(
        messages: List<ChatMessageRequest>,
        tools: List<Tool>? = null,
        systemPrompt: String? = null
    ): Result<ChatCompletionResponse> {
        return withContext(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            try {
                val apiMessages = if (systemPrompt != null) {
                    listOf(ChatMessageRequest(role = "system", content = systemPrompt)) + messages
                } else {
                    messages
                }
                
                val request = ChatCompletionRequest(
                    model = model,
                    messages = apiMessages,
                    max_tokens = 2000,
                    tools = tools
                )
                
                val response = api.createChatCompletion(
                    authorization = "Bearer $apiKey",
                    contentType = "application/json",
                    request = request
                )
                
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                
                Log.d("DeepSeekService", "Response received in ${responseTime}ms")
                Log.d("DeepSeekService", "Usage: ${response.usage}")
                
                Result.success(response)
            } catch (e: HttpException) {
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                val errorBody = e.response()?.errorBody()?.string()
                Log.e("DeepSeekService", "HTTP Error ${e.code()} in ${responseTime}ms: $errorBody")
                Result.failure(e)
            } catch (e: Exception) {
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                Log.e("DeepSeekService", "Error in ${responseTime}ms: ${e.message}")
                Result.failure(e)
            }
        }
    }
    
    // Backward compatibility method
    suspend fun generateResponse(userMessage: String): String {
        return withContext(Dispatchers.IO) {
            val messages = listOf(
                ChatMessageRequest(role = "user", content = userMessage)
            )
            val systemPrompt = "Ты - полезный ассистент. Отвечай на вопросы пользователя дружелюбно и информативно."
            
            val result = sendMessage(messages, systemPrompt = systemPrompt)
            
            result.fold(
                onSuccess = { response ->
                    val content = response.choices.firstOrNull()?.message?.content
                        ?: "Извините, не удалось получить ответ."
                    
                    val usage = response.usage
                    val promptTokens = usage?.prompt_tokens ?: 0
                    val completionTokens = usage?.completion_tokens ?: 0
                    val totalTokens = usage?.total_tokens ?: (promptTokens + completionTokens)
                    
                    val tokensInfo = if (totalTokens > 0) {
                        "🔢 Токены: входные $promptTokens, выходные $completionTokens, всего $totalTokens"
                    } else {
                        "🔢 Токены: информация недоступна"
                    }
                    
                    "$content\n\n$tokensInfo"
                },
                onFailure = { error ->
                    "Произошла ошибка: ${error.message}"
                }
            )
        }
    }
}
