package com.example.aiadvent_1.models

data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessageRequest>,
    val max_tokens: Int? = null,
    val stop: List<String>? = null,
    val tools: List<Tool>? = null
)

data class ChatMessageRequest(
    val role: String,
    val content: String,
    val tool_call_id: String? = null,
    val name: String? = null
)

data class ChatCompletionResponse(
    val choices: List<Choice>,
    val usage: Usage? = null
)

data class Usage(
    val prompt_tokens: Int? = null,
    val completion_tokens: Int? = null,
    val total_tokens: Int? = null
)

data class Choice(
    val message: ChatMessageResponse,
    val finish_reason: String? = null
)

data class ChatMessageResponse(
    val role: String? = null,
    val content: String,
    val tool_calls: List<ToolCall>? = null
)

data class Tool(
    val type: String,
    val function: FunctionDefinition
)

data class FunctionDefinition(
    val name: String,
    val description: String,
    val parameters: Map<String, Any>
)

data class ToolCall(
    val id: String,
    val type: String,
    val function: ToolCallFunction
)

data class ToolCallFunction(
    val name: String,
    val arguments: String
)

// Token statistics model
@androidx.compose.runtime.Immutable
data class TokenStats(
    val sessionPromptTokens: Int = 0,
    val sessionCompletionTokens: Int = 0,
    val sessionTotalTokens: Int = 0,
    val totalPromptTokens: Long = 0,
    val totalCompletionTokens: Long = 0,
    val totalTokensAllTime: Long = 0
) {
    fun addUsage(usage: Usage?): TokenStats {
        val promptTokens = usage?.prompt_tokens ?: 0
        val completionTokens = usage?.completion_tokens ?: 0
        val totalTokens = usage?.total_tokens ?: (promptTokens + completionTokens)
        
        return copy(
            sessionPromptTokens = sessionPromptTokens + promptTokens,
            sessionCompletionTokens = sessionCompletionTokens + completionTokens,
            sessionTotalTokens = sessionTotalTokens + totalTokens,
            totalPromptTokens = totalPromptTokens + promptTokens,
            totalCompletionTokens = totalCompletionTokens + completionTokens,
            totalTokensAllTime = totalTokensAllTime + totalTokens
        )
    }
}
