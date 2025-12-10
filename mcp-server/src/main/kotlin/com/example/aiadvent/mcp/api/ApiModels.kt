package com.example.aiadvent.mcp.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Модели данных для API, совместимые с OpenAI/DeepSeek форматом

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessageRequest>,
    val max_tokens: Int? = null,
    val temperature: Double? = null,
    val stop: List<String>? = null
)

@Serializable
data class ChatMessageRequest(
    val role: String, // "system", "user", "assistant"
    val content: String
)

@Serializable
data class ChatCompletionResponse(
    val id: String = "chatcmpl-${System.currentTimeMillis()}",
    @SerialName("object") val objectType: String = "chat.completion",
    val created: Long = System.currentTimeMillis() / 1000,
    val model: String,
    val choices: List<Choice>,
    val usage: Usage? = null
)

@Serializable
data class Choice(
    val index: Int = 0,
    val message: ChatMessageResponse,
    val finish_reason: String = "stop"
)

@Serializable
data class ChatMessageResponse(
    val role: String = "assistant",
    val content: String
)

@Serializable
data class Usage(
    val prompt_tokens: Int,
    val completion_tokens: Int,
    val total_tokens: Int
)

@Serializable
data class ErrorResponse(
    val error: ErrorDetail
)

@Serializable
data class ErrorDetail(
    val message: String,
    val type: String = "invalid_request_error",
    val code: String? = null
)
