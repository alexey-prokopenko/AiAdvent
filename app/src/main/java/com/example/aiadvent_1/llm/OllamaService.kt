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
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface OllamaApi {
    @POST("api/chat")
    suspend fun createChatCompletion(
        @Body request: OllamaChatRequest
    ): OllamaChatResponse
    
    @POST("api/embeddings")
    suspend fun createEmbedding(
        @Body request: OllamaEmbeddingRequest
    ): OllamaEmbeddingResponse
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

data class OllamaEmbeddingRequest(
    val model: String,
    val prompt: String
)

data class OllamaEmbeddingResponse(
    val embedding: List<Double>
)

class OllamaService(
    private val baseUrl: String = "http://10.0.2.2:11434/", // 10.0.2.2 для Android эмулятора
    private val model: String = "mistral:7b"
) {
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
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
    
    suspend fun sendMessage(
        messages: List<ChatMessageRequest>,
        systemPrompt: String? = null
    ): Result<ChatCompletionResponse> {
        return withContext(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            try {
                val ollamaMessages = mutableListOf<OllamaMessage>()
                
                if (systemPrompt != null) {
                    ollamaMessages.add(OllamaMessage(role = "system", content = systemPrompt))
                }
                
                ollamaMessages.addAll(messages.map { 
                    OllamaMessage(role = it.role, content = it.content) 
                })
                
                val request = OllamaChatRequest(
                    model = model,
                    messages = ollamaMessages,
                    stream = false
                )
                
                val response = api.createChatCompletion(request)
                
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                
                val promptTokens = response.prompt_eval_count ?: 0
                val completionTokens = response.eval_count ?: 0
                val totalTokens = promptTokens + completionTokens
                
                Log.d("OllamaService", "Response received in ${responseTime}ms")
                Log.d("OllamaService", "Tokens - Prompt: $promptTokens, Completion: $completionTokens, Total: $totalTokens")
                
                // Convert to standard ChatCompletionResponse
                val standardResponse = ChatCompletionResponse(
                    choices = listOf(
                        Choice(
                            message = ChatMessageResponse(
                                role = response.message.role,
                                content = response.message.content
                            ),
                            finish_reason = if (response.done) "stop" else "length"
                        )
                    ),
                    usage = Usage(
                        prompt_tokens = promptTokens,
                        completion_tokens = completionTokens,
                        total_tokens = totalTokens
                    )
                )
                
                Result.success(standardResponse)
            } catch (e: HttpException) {
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                val errorBody = e.response()?.errorBody()?.string()
                Log.e("OllamaService", "HTTP Error ${e.code()} in ${responseTime}ms: $errorBody")
                Result.failure(e)
            } catch (e: Exception) {
                val endTime = System.currentTimeMillis()
                val responseTime = endTime - startTime
                Log.e("OllamaService", "Error in ${responseTime}ms: ${e.message}")
                Result.failure(e)
            }
        }
    }
    
    suspend fun getEmbedding(text: String): Result<List<Double>> {
        return withContext(Dispatchers.IO) {
            try {
                val request = OllamaEmbeddingRequest(
                    model = model,
                    prompt = text
                )
                
                val response = api.createEmbedding(request)
                Result.success(response.embedding)
            } catch (e: Exception) {
                Log.e("OllamaService", "Error getting embedding: ${e.message}")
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
                    val errorMsg = error.message ?: "Unknown error"
                    "Произошла ошибка: $errorMsg\n\nУбедитесь, что:\n1. Ollama запущен на вашем компьютере\n2. Для эмулятора используется адрес: http://10.0.2.2:11434/\n3. Для физического устройства используйте IP вашего компьютера"
                }
            )
        }
    }
}
