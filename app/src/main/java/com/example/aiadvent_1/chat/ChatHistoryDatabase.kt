package com.example.aiadvent_1.chat

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * База данных для хранения истории диалога
 */
@Database(
    entities = [ChatMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ChatHistoryDatabase : RoomDatabase() {
    
    abstract fun chatHistoryDao(): ChatHistoryDao
    
    companion object {
        @Volatile
        private var INSTANCE: ChatHistoryDatabase? = null
        
        fun getDatabase(context: Context): ChatHistoryDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ChatHistoryDatabase::class.java,
                    "chat_history_database"
                )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}


