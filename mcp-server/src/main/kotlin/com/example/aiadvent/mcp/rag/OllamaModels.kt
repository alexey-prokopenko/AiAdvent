package com.example.aiadvent.mcp.rag

import kotlinx.serialization.Serializable

@Serializable
data class OllamaEmbeddingsRequest(
    val model: String = "nomic-embed-text",
    val prompt: String
)

@Serializable
data class OllamaEmbeddingsResponse(
    val embedding: List<Double>
)

@Serializable
data class OllamaChatMessage(
    val role: String, // "system", "user", "assistant"
    val content: String
)

@Serializable
data class OllamaChatRequest(
    val model: String,
    val messages: List<OllamaChatMessage>,
    val stream: Boolean = false,
    val options: OllamaChatOptions? = null
)

@Serializable
data class OllamaChatOptions(
    val temperature: Double? = null,
    val top_p: Double? = null,
    val top_k: Int? = null,
    val num_predict: Int? = null, // max_tokens equivalent
    val num_ctx: Int? = null, // context window
    val repeat_penalty: Double? = null
)

@Serializable
data class OllamaChatResponse(
    val model: String,
    val created_at: String,
    val message: OllamaChatMessage,
    val done: Boolean,
    val total_duration: Long? = null,
    val load_duration: Long? = null,
    val prompt_eval_count: Int? = null,
    val prompt_eval_duration: Long? = null,
    val eval_count: Int? = null,
    val eval_duration: Long? = null
)

