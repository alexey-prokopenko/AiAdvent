package com.example.aiadvent_1

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log

class SpeechRecognitionManager(private val context: Context) {
    
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    var onResult: ((String) -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    var onListeningStateChanged: ((Boolean) -> Unit)? = null
    
    init {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(createRecognitionListener())
        } else {
            Log.e("SpeechRecognitionManager", "Speech recognition is not available on this device")
        }
    }
    
    fun isAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context) && speechRecognizer != null
    }
    
    fun startListening() {
        if (!isAvailable()) {
            onError?.invoke("Распознавание речи недоступно на этом устройстве")
            return
        }
        
        if (isListening) {
            Log.w("SpeechRecognitionManager", "Already listening")
            return
        }
        
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        
        try {
            speechRecognizer?.startListening(intent)
            isListening = true
            onListeningStateChanged?.invoke(true)
            Log.d("SpeechRecognitionManager", "Started listening")
        } catch (e: Exception) {
            Log.e("SpeechRecognitionManager", "Error starting recognition", e)
            isListening = false
            onListeningStateChanged?.invoke(false)
            onError?.invoke("Ошибка запуска распознавания: ${e.message}")
        }
    }
    
    fun stopListening() {
        if (!isListening) return
        
        try {
            speechRecognizer?.stopListening()
            isListening = false
            onListeningStateChanged?.invoke(false)
            Log.d("SpeechRecognitionManager", "Stopped listening")
        } catch (e: Exception) {
            Log.e("SpeechRecognitionManager", "Error stopping recognition", e)
            isListening = false
            onListeningStateChanged?.invoke(false)
        }
    }
    
    fun cancel() {
        try {
            speechRecognizer?.cancel()
            isListening = false
            onListeningStateChanged?.invoke(false)
            Log.d("SpeechRecognitionManager", "Cancelled recognition")
        } catch (e: Exception) {
            Log.e("SpeechRecognitionManager", "Error cancelling recognition", e)
            isListening = false
            onListeningStateChanged?.invoke(false)
        }
    }
    
    fun getListeningState(): Boolean = isListening
    
    fun destroy() {
        cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
        Log.d("SpeechRecognitionManager", "Destroyed speech recognizer")
    }
    
    private fun createRecognitionListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                Log.d("SpeechRecognitionManager", "Ready for speech")
            }
            
            override fun onBeginningOfSpeech() {
                Log.d("SpeechRecognitionManager", "Beginning of speech")
            }
            
            override fun onRmsChanged(rmsdB: Float) {
                // Можно использовать для визуализации уровня звука
            }
            
            override fun onBufferReceived(buffer: ByteArray?) {
                // Не используется
            }
            
            override fun onEndOfSpeech() {
                Log.d("SpeechRecognitionManager", "End of speech")
                isListening = false
                onListeningStateChanged?.invoke(false)
            }
            
            override fun onError(error: Int) {
                isListening = false
                onListeningStateChanged?.invoke(false)
                
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Ошибка записи аудио"
                    SpeechRecognizer.ERROR_CLIENT -> "Ошибка клиента"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Недостаточно разрешений"
                    SpeechRecognizer.ERROR_NETWORK -> "Ошибка сети"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Таймаут сети"
                    SpeechRecognizer.ERROR_NO_MATCH -> "Не удалось распознать речь"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Распознаватель занят"
                    SpeechRecognizer.ERROR_SERVER -> "Ошибка сервера"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Таймаут речи"
                    else -> "Неизвестная ошибка распознавания"
                }
                
                Log.e("SpeechRecognitionManager", "Recognition error: $error - $errorMessage")
                onError?.invoke(errorMessage)
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                
                isListening = false
                onListeningStateChanged?.invoke(false)
                
                if (text.isNotBlank()) {
                    Log.d("SpeechRecognitionManager", "Recognition result: $text")
                    onResult?.invoke(text)
                } else {
                    Log.w("SpeechRecognitionManager", "Empty recognition result")
                    onError?.invoke("Не удалось распознать речь")
                }
            }
            
            override fun onPartialResults(partialResults: Bundle?) {
                // Можно использовать для отображения частичных результатов
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                if (text.isNotBlank()) {
                    Log.d("SpeechRecognitionManager", "Partial result: $text")
                }
            }
            
            override fun onEvent(eventType: Int, params: Bundle?) {
                // Не используется
            }
        }
    }
}
