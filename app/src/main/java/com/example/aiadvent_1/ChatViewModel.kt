package com.example.aiadvent_1

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class LLMProvider {
    DEEPSEEK,
    OLLAMA
}

class ChatViewModel(
    application: Application,
    private val llmProvider: LLMProvider = LLMProvider.OLLAMA // По умолчанию используем Ollama
) : AndroidViewModel(application) {
    private val deepSeekService = DeepSeekService()
    private val ollamaService = OllamaService()
    private val dataLoader = DataLoader(application.applicationContext)
    
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _currentProvider = MutableStateFlow(llmProvider)
    val currentProvider: StateFlow<LLMProvider> = _currentProvider.asStateFlow()
    
    private val _dataContext = MutableStateFlow<DataContext?>(null)
    val dataContext: StateFlow<DataContext?> = _dataContext.asStateFlow()
    
    private val _isLoadingData = MutableStateFlow(false)
    val isLoadingData: StateFlow<Boolean> = _isLoadingData.asStateFlow()
    
    fun sendMessage(message: String) {
        if (message.isBlank()) return

        val userMessage = ChatMessage(message, true)
        _messages.value = _messages.value + userMessage

        _isLoading.value = true

        viewModelScope.launch {
            try {
                val currentDataContext = _dataContext.value
                
                // Если есть контекст данных и используется Ollama, используем анализ данных
                val response = when {
                    currentDataContext != null && _currentProvider.value == LLMProvider.OLLAMA -> {
                        ollamaService.analyzeData(message, currentDataContext)
                    }
                    _currentProvider.value == LLMProvider.DEEPSEEK -> {
                        deepSeekService.generateResponse(message)
                    }
                    else -> {
                        ollamaService.generateResponse(message)
                    }
                }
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
    
    fun switchProvider(provider: LLMProvider) {
        _currentProvider.value = provider
    }
    
    /**
     * Загружает файл данных
     */
    fun loadDataFile(uri: Uri, fileName: String) {
        _isLoadingData.value = true
        
        viewModelScope.launch {
            try {
                val dataContext = dataLoader.loadFile(uri, fileName)
                if (dataContext != null) {
                    _dataContext.value = dataContext
                    // Добавляем сообщение о загруженных данных
                    val infoMessage = ChatMessage(
                        "✅ Данные загружены: ${dataContext.name}\n" +
                                "Тип: ${dataContext.type}\n" +
                                "Размер: ${formatFileSize(dataContext.metadata.sizeBytes)}\n" +
                                (dataContext.metadata.rowCount?.let { "Строк: $it\n" } ?: "") +
                                (dataContext.metadata.columnCount?.let { "Колонок: $it" } ?: ""),
                        false
                    )
                    _messages.value = _messages.value + infoMessage
                } else {
                    val errorMessage = ChatMessage(
                        "❌ Не удалось загрузить файл. Проверьте формат файла (CSV, JSON) и размер (макс. 50MB).",
                        false
                    )
                    _messages.value = _messages.value + errorMessage
                }
            } catch (e: Exception) {
                val errorMessage = ChatMessage("Ошибка загрузки файла: ${e.message}", false)
                _messages.value = _messages.value + errorMessage
            } finally {
                _isLoadingData.value = false
            }
        }
    }
    
    /**
     * Загружает логи приложения
     */
    fun loadAppLogs() {
        _isLoadingData.value = true
        
        viewModelScope.launch {
            try {
                val dataContext = dataLoader.loadAppLogs()
                if (dataContext != null) {
                    _dataContext.value = dataContext
                    // Добавляем сообщение о загруженных данных
                    val infoMessage = ChatMessage(
                        "✅ Логи загружены\n" +
                                "Записей: ${dataContext.metadata.rowCount ?: 0}\n" +
                                "Размер: ${formatFileSize(dataContext.metadata.sizeBytes)}\n" +
                                "Период: ${(dataContext.structuredData as? StructuredData.LogsData)?.timeRange ?: "неизвестно"}",
                        false
                    )
                    _messages.value = _messages.value + infoMessage
                } else {
                    val errorMessage = ChatMessage(
                        "❌ Не удалось загрузить логи. Убедитесь, что приложение имеет разрешение на чтение логов.",
                        false
                    )
                    _messages.value = _messages.value + errorMessage
                }
            } catch (e: Exception) {
                val errorMessage = ChatMessage("Ошибка загрузки логов: ${e.message}", false)
                _messages.value = _messages.value + errorMessage
            } finally {
                _isLoadingData.value = false
            }
        }
    }
    
    /**
     * Очищает загруженные данные
     */
    fun clearData() {
        _dataContext.value = null
        val infoMessage = ChatMessage("Данные очищены", false)
        _messages.value = _messages.value + infoMessage
    }
    
    private fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> "${bytes / 1024 / 1024} MB"
        }
    }
} 