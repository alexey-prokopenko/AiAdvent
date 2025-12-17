package com.example.aiadvent_1.viewmodels

import android.content.Context
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aiadvent_1.models.ChatMessage
import com.example.aiadvent_1.chat.ChatHistoryDao
import com.example.aiadvent_1.chat.ChatMessageEntity
import com.example.aiadvent_1.llm.DeepSeekService
import com.example.aiadvent_1.llm.LLMProvider
import com.example.aiadvent_1.llm.LLMRouter
import com.example.aiadvent_1.llm.OllamaService
import com.example.aiadvent_1.models.*
import com.example.aiadvent_1.profile.UserProfile
import com.example.aiadvent_1.profile.UserProfileRepository
import kotlinx.coroutines.launch

class UnifiedViewModel(
    private val context: Context,
    private val chatHistoryDao: ChatHistoryDao,
    private val userProfileRepository: UserProfileRepository
) : ViewModel() {
    
    // LLM Services
    private val deepSeekService = DeepSeekService()
    private val ollamaService = OllamaService()
    private val llmRouter = LLMRouter(deepSeekService, ollamaService)
    
    // UI State
    val messages = mutableStateListOf<ChatMessage>()
    val isLoading = mutableStateOf(false)
    val currentProvider = mutableStateOf(LLMProvider.DEEPSEEK)
    val userProfile = mutableStateOf<UserProfile?>(null)
    val tokenStats = mutableStateOf(TokenStats())
    val errorMessage = mutableStateOf<String?>(null)
    
    // MCP Tools state (will be populated when MCP is integrated)
    val mcpToolsAvailable = mutableStateOf(false)
    val activeTools = mutableStateListOf<Tool>()
    
    // RAG state
    val ragEnabled = mutableStateOf(false)
    val documentsCount = mutableStateOf(0)
    
    // RAG Service
    private val ragService = com.example.aiadvent_1.rag.RAGService(context)
    
    init {
        loadUserProfile()
        loadChatHistory()
        updateDocumentsCount()
    }
    
    private fun updateDocumentsCount() {
        viewModelScope.launch {
            try {
                val docDb = com.example.aiadvent_1.rag.indexing.DocumentDatabase.getDatabase(context)
                documentsCount.value = docDb.documentDao().getDocumentCount()
            } catch (e: Exception) {
                Log.e("UnifiedViewModel", "Error getting document count: ${e.message}")
            }
        }
    }
    
    private fun loadUserProfile() {
        viewModelScope.launch {
            try {
                val profile = userProfileRepository.loadUserProfile()
                userProfile.value = profile
                Log.d("UnifiedViewModel", "User profile loaded: ${profile.name}")
            } catch (e: Exception) {
                Log.e("UnifiedViewModel", "Error loading user profile: ${e.message}")
            }
        }
    }
    
    private fun loadChatHistory() {
        viewModelScope.launch {
            try {
                val history = chatHistoryDao.getAllMessagesSync()
                messages.clear()
                messages.addAll(history.map { entity ->
                    ChatMessage(
                        text = entity.text,
                        isFromUser = entity.isFromUser,
                        timestamp = entity.timestamp
                    )
                })
                Log.d("UnifiedViewModel", "Loaded ${messages.size} messages from history")
            } catch (e: Exception) {
                Log.e("UnifiedViewModel", "Error loading chat history: ${e.message}")
            }
        }
    }
    
    fun sendMessage(content: String, useRag: Boolean = ragEnabled.value) {
        if (content.isBlank() || isLoading.value) return
        
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            
            // Add user message
            val userMessage = ChatMessage(
                text = content,
                isFromUser = true,
                timestamp = System.currentTimeMillis()
            )
            messages.add(userMessage)
            
            // Save to database
            saveMessageToDb(userMessage)
            
            try {
                // Check if RAG should be used
                if (useRag && documentsCount.value > 0) {
                    // Use RAG for response
                    val ragResponse = ragService.generateResponseWithRAG(content)
                    
                    // Add RAG response message
                    val ragMessage = ChatMessage(
                        text = ragResponse.answer,
                        isFromUser = false,
                        timestamp = System.currentTimeMillis()
                    )
                    messages.add(ragMessage)
                    saveMessageToDb(ragMessage)
                    
                    // Update token stats from RAG
                    ragResponse.usage?.let { usage ->
                        val oldStats = tokenStats.value
                        val newStats = oldStats.addUsage(usage)
                        tokenStats.value = newStats
                        Log.d("UnifiedViewModel", "RAG token stats updated from $oldStats to $newStats")
                    }
                    
                    Log.d("UnifiedViewModel", "RAG response: ${ragResponse.retrievedChunks.size} chunks used, usage: ${ragResponse.usage}")
                } else {
                    // Regular LLM response
                    // Build system prompt with user profile context
                    val systemPrompt = buildSystemPrompt(userProfile.value)
                    
                    // Convert messages to API format
                    val apiMessages = listOf(
                        ChatMessageRequest(role = "user", content = content)
                    )
                    
                    // Get tools if available
                    val tools = if (mcpToolsAvailable.value) activeTools.toList() else null
                    
                    // Send to LLM
                    val result = llmRouter.sendMessage(
                        provider = currentProvider.value,
                        messages = apiMessages,
                        tools = tools,
                        systemPrompt = systemPrompt
                    )
                    
                    result.fold(
                        onSuccess = { response ->
                            handleSuccessfulResponse(response)
                        },
                        onFailure = { error ->
                            handleError(error)
                        }
                    )
                }
            } catch (e: Exception) {
                handleError(e)
            } finally {
                isLoading.value = false
            }
        }
    }
    
    private fun handleSuccessfulResponse(response: ChatCompletionResponse) {
        val choice = response.choices.firstOrNull()
        if (choice != null) {
            val content = choice.message.content
            
            // Check if there are tool calls
            val toolCalls = choice.message.tool_calls
            if (!toolCalls.isNullOrEmpty()) {
                // Handle tool calls (will be implemented when MCP is integrated)
                Log.d("UnifiedViewModel", "Received ${toolCalls.size} tool calls")
                // For now, just show the content
            }
            
            // Add assistant message
            val assistantMessage = ChatMessage(
                text = content,
                isFromUser = false,
                timestamp = System.currentTimeMillis()
            )
            messages.add(assistantMessage)
            
            // Save to database
            saveMessageToDb(assistantMessage)
            
            // Update token stats
            val usage = response.usage
            Log.d("UnifiedViewModel", "Response usage: $usage")
            if (usage != null) {
                val oldStats = tokenStats.value
                val newStats = oldStats.addUsage(usage)
                tokenStats.value = newStats
                Log.d("UnifiedViewModel", "Token stats updated from $oldStats to $newStats")
            } else {
                Log.w("UnifiedViewModel", "Usage is null in response!")
            }
        }
    }
    
    private fun handleError(error: Throwable) {
        val errorText = "Ошибка: ${error.message}"
        errorMessage.value = errorText
        
        val errorMsg = ChatMessage(
            text = errorText,
            isFromUser = false,
            timestamp = System.currentTimeMillis()
        )
        messages.add(errorMsg)
        
        Log.e("UnifiedViewModel", "Error sending message", error)
    }
    
    private fun buildSystemPrompt(profile: UserProfile?): String {
        return if (profile != null && profile.name.isNotEmpty()) {
            """
            Ты - личный AI-помощник пользователя.
            
            Информация о пользователе:
            - Имя: ${profile.name}
            - Интересы: ${profile.interests.joinToString(", ")}
            - Привычки: ${profile.habits.joinToString(", ")}
            - Режим дня: подъем в ${profile.dailyRoutine.wakeUpTime}, работа ${profile.dailyRoutine.workHours}, сон в ${profile.dailyRoutine.bedtime}
            - Стиль общения: ${profile.preferences.communicationStyle}
            - Предпочитаемая длина ответов: ${profile.preferences.responseLength}
            
            Используй эту информацию для персонализированных ответов.
            """.trimIndent()
        } else {
            "Ты - полезный ассистент. Отвечай на вопросы пользователя дружелюбно и информативно."
        }
    }
    
    private fun saveMessageToDb(message: ChatMessage) {
        viewModelScope.launch {
            try {
                val entity = ChatMessageEntity(
                    text = message.text,
                    isFromUser = message.isFromUser,
                    timestamp = message.timestamp,
                    provider = currentProvider.value.name
                )
                chatHistoryDao.insertMessage(entity)
            } catch (e: Exception) {
                Log.e("UnifiedViewModel", "Error saving message to DB: ${e.message}")
            }
        }
    }
    
    fun switchProvider(provider: LLMProvider) {
        currentProvider.value = provider
        Log.d("UnifiedViewModel", "Switched to provider: $provider")
    }
    
    fun clearHistory() {
        viewModelScope.launch {
            try {
                messages.clear()
                chatHistoryDao.clearAllMessages()
                tokenStats.value = TokenStats()
                Log.d("UnifiedViewModel", "Chat history cleared")
            } catch (e: Exception) {
                Log.e("UnifiedViewModel", "Error clearing history: ${e.message}")
            }
        }
    }
    
    suspend fun updateUserProfile(profile: UserProfile) {
        try {
            userProfileRepository.saveUserProfile(profile)
            userProfile.value = profile
            Log.d("UnifiedViewModel", "User profile updated")
        } catch (e: Exception) {
            Log.e("UnifiedViewModel", "Error updating profile: ${e.message}")
        }
    }
    
    fun enableRag(enabled: Boolean) {
        ragEnabled.value = enabled
        updateDocumentsCount()
        Log.d("UnifiedViewModel", "RAG ${if (enabled) "enabled" else "disabled"}, ${documentsCount.value} documents available")
    }
    
    fun addMcpTool(tool: Tool) {
        if (!activeTools.contains(tool)) {
            activeTools.add(tool)
            mcpToolsAvailable.value = activeTools.isNotEmpty()
            Log.d("UnifiedViewModel", "MCP tool added: ${tool.function.name}")
        }
    }
    
    fun removeMcpTool(tool: Tool) {
        activeTools.remove(tool)
        mcpToolsAvailable.value = activeTools.isNotEmpty()
        Log.d("UnifiedViewModel", "MCP tool removed: ${tool.function.name}")
    }
}
