package com.example.aiadvent_1.chat

import androidx.room.*
import androidx.room.Dao
import kotlinx.coroutines.flow.Flow

/**
 * DAO для работы с историей диалога
 */
@Dao
interface ChatHistoryDao {
    
    /**
     * Получить все сообщения в порядке добавления
     */
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessageEntity>>
    
    /**
     * Получить все сообщения синхронно (для инициализации)
     */
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    suspend fun getAllMessagesSync(): List<ChatMessageEntity>
    
    /**
     * Получить последние N сообщений
     */
    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int): List<ChatMessageEntity>
    
    /**
     * Вставить сообщение
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long
    
    /**
     * Вставить несколько сообщений
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessageEntity>)
    
    /**
     * Удалить сообщение
     */
    @Delete
    suspend fun deleteMessage(message: ChatMessageEntity)
    
    /**
     * Удалить все сообщения
     */
    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()
    
    /**
     * Получить количество сообщений
     */
    @Query("SELECT COUNT(*) FROM chat_messages")
    suspend fun getMessageCount(): Int
}


