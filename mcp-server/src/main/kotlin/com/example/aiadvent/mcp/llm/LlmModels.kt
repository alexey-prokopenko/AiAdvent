package com.example.aiadvent.mcp.llm

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessageRequest>,
    val tools: List<JsonObject>? = null,
    val tool_choice: String? = null,
    val max_tokens: Int? = null
)

@Serializable
data class ChatMessageRequest(
    val role: String,
    val content: String
)

@Serializable
data class ChatCompletionResponse(
    val choices: List<Choice>,
    val usage: Usage? = null
)

@Serializable
data class Usage(
    val prompt_tokens: Int? = null,
    val completion_tokens: Int? = null,
    val total_tokens: Int? = null
)

@Serializable
data class Choice(
    val message: ChatMessageResponse
)

@Serializable
data class ChatMessageResponse(
    val role: String? = null,
    val content: String? = null,
    val tool_calls: List<ToolCallResponse>? = null
)

@Serializable
data class ToolCallResponse(
    val id: String? = null,
    val type: String? = null,
    val function: FunctionCall? = null
)

@Serializable
data class FunctionCall(
    val name: String? = null,
    val arguments: String? = null
)

