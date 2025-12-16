package com.example.aiadvent_1

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val deepSeekService = DeepSeekService()
    private val speechRecognitionManager = SpeechRecognitionManager(application)
    
    init {
        // Настройка callbacks для распознавания речи
        speechRecognitionManager.onResult = { text ->
            android.util.Log.d("ChatViewModel", "Speech recognition result: $text")
            sendMessage(text)
        }
        
        speechRecognitionManager.onError = { error ->
            android.util.Log.e("ChatViewModel", "Speech recognition error: $error")
            viewModelScope.launch {
                _recognitionError.value = error
            }
        }
        
        speechRecognitionManager.onListeningStateChanged = { isListening ->
            viewModelScope.launch {
                _isListening.value = isListening
                if (!isListening) {
                    // Сбрасываем ошибку при остановке прослушивания
                    _recognitionError.value = null
                }
            }
        }
    }
    
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()
    
    private val _recognitionError = MutableStateFlow<String?>(null)
    val recognitionError: StateFlow<String?> = _recognitionError.asStateFlow()
    
    fun sendMessage(message: String) {
        if (message.isBlank()) return

        val userMessage = ChatMessage(message, true)
        _messages.value = _messages.value + userMessage

        _isLoading.value = true

        viewModelScope.launch {
            try {
                // Передаем только текущее сообщение пользователя без истории
                val response = deepSeekService.generateResponse(message)
                val aiMessage = ChatMessage(response, false)
                _messages.value = _messages.value + aiMessage
            } catch (e: Exception) {
                val errorMessage = ChatMessage("Произошла ошибка: ${e.message}", false)
                _messages.value = _messages.value + errorMessage
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun clearChat() {
        _messages.value = emptyList()
    }
    
    fun startVoiceInput() {
        if (!speechRecognitionManager.isAvailable()) {
            viewModelScope.launch {
                _recognitionError.value = "Распознавание речи недоступно"
            }
            return
        }
        
        if (_isListening.value) {
            stopVoiceInput()
        } else {
            speechRecognitionManager.startListening()
        }
    }
    
    fun stopVoiceInput() {
        speechRecognitionManager.stopListening()
    }
    
    override fun onCleared() {
        super.onCleared()
        speechRecognitionManager.destroy()
    }
} 