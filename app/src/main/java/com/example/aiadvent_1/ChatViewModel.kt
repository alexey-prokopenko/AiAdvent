package com.example.aiadvent_1

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.aiadvent_1.chat.ChatHistoryDatabase
import com.example.aiadvent_1.rag.RAGService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    
    companion object {
        private const val TAG = "ChatViewModel"
        private const val DEFAULT_TOP_K = 4
        private const val DEFAULT_USE_FILTER = true
        private const val DEFAULT_USE_RERANKING = false
    }
    
    private val deepSeekService = DeepSeekService()
    private val ragService = RAGService(getApplication(), deepSeekService)
    
    private val chatHistoryDatabase = ChatHistoryDatabase.getDatabase(getApplication())
    private val chatHistoryDao = chatHistoryDatabase.chatHistoryDao()
    
    // Загружаем сообщения из базы данных
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    init {
        loadChatHistory()
    }
    
    /**
     * Загружает историю чата из базы данных
     * Flow автоматически обновит UI при изменениях в БД
     */
    private fun loadChatHistory() {
        viewModelScope.launch {
            try {
                chatHistoryDao.getAllMessages().collect { entities ->
                    _messages.value = entities.map { ChatMessage.fromEntity(it) }
                }
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Ошибка при загрузке истории чата", e)
                _messages.value = emptyList()
            }
        }
    }
    
    /**
     * Сохраняет сообщение в базу данных
     * @return true если сохранение прошло успешно, false в случае ошибки
     */
    private suspend fun saveMessage(message: ChatMessage): Boolean {
        return try {
            chatHistoryDao.insertMessage(message.toEntity())
            true
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Ошибка при сохранении сообщения", e)
            false
        }
    }
    
    /**
     * Отправляет сообщение пользователя и генерирует ответ с использованием RAG
     */
    fun sendMessage(message: String) {
        if (message.isBlank()) {
            android.util.Log.w(TAG, "Попытка отправить пустое сообщение")
            return
        }

        val userMessage = ChatMessage(message, true)
        
        // Сохраняем сообщение пользователя в базу данных
        // Flow автоматически обновит UI при добавлении сообщения в БД
        viewModelScope.launch {
            if (!saveMessage(userMessage)) {
                android.util.Log.w(TAG, "Не удалось сохранить сообщение пользователя")
            }
        }

        _isLoading.value = true

        viewModelScope.launch {
            try {
                val ragResponse = ragService.generateResponseWithRAG(
                    question = message,
                    topK = DEFAULT_TOP_K,
                    useFilter = DEFAULT_USE_FILTER,
                    useReranking = DEFAULT_USE_RERANKING
                )
                val aiMessage = ChatMessage(ragResponse.answer, false)
                
                if (!saveMessage(aiMessage)) {
                    android.util.Log.w(TAG, "Не удалось сохранить ответ AI")
                }
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Ошибка при генерации ответа", e)
                val errorMessage = ChatMessage(
                    "Произошла ошибка при генерации ответа: ${e.message ?: "Неизвестная ошибка"}",
                    false
                )
                saveMessage(errorMessage)
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Очищает историю диалога (из базы данных)
     * Flow автоматически обновит UI при очистке БД
     */
    fun clearChat() {
        viewModelScope.launch {
            try {
                chatHistoryDao.clearAllMessages()
                android.util.Log.d(TAG, "История чата очищена")
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Ошибка при очистке истории", e)
            }
        }
    }
} 