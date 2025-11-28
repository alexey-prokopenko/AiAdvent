package com.example.aiadvent_1

import com.example.aiadvent_1.chat.ChatMessageEntity

data class ChatMessage(
    val text: String,
    val isFromUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
) {
    init {
        require(text.isNotBlank()) { "Текст сообщения не может быть пустым" }
        require(timestamp > 0) { "Временная метка должна быть положительным числом" }
    }
    
    /**
     * Конвертирует ChatMessage в ChatMessageEntity для сохранения в БД
     */
    fun toEntity(): ChatMessageEntity {
        return ChatMessageEntity(
            text = text.trim(),
            isFromUser = isFromUser,
            timestamp = timestamp
        )
    }
    
    companion object {
        /**
         * Создает ChatMessage из ChatMessageEntity
         * @throws IllegalArgumentException если данные некорректны
         */
        fun fromEntity(entity: ChatMessageEntity): ChatMessage {
            return ChatMessage(
                text = entity.text,
                isFromUser = entity.isFromUser,
                timestamp = entity.timestamp
            )
        }
        
        /**
         * Создает ChatMessage с валидацией
         * @param text Текст сообщения (будет обрезан от пробелов)
         * @param isFromUser Флаг, указывающий, что сообщение от пользователя
         * @param timestamp Временная метка (по умолчанию текущее время)
         * @return Валидный ChatMessage
         * @throws IllegalArgumentException если текст пустой
         */
        fun create(
            text: String,
            isFromUser: Boolean,
            timestamp: Long = System.currentTimeMillis()
        ): ChatMessage {
            val trimmedText = text.trim()
            require(trimmedText.isNotBlank()) { "Текст сообщения не может быть пустым" }
            return ChatMessage(trimmedText, isFromUser, timestamp)
        }
    }
} 