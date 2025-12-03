package com.example.aiadvent_1.chat

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity для хранения сообщений чата в базе данных Room
 */
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val text: String,
    val isFromUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)


