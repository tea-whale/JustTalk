package com.example.JustTalk.storage

import android.content.Context
import androidx.room.*

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories WHERE `key` = :key")
    suspend fun getMemory(key: String): MemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity)

    // Session methods
    @Query("SELECT * FROM chat_sessions ORDER BY lastTimestamp DESC")
    suspend fun getAllSessions(): List<ChatSessionEntity>

    @Insert
    suspend fun insertSession(session: ChatSessionEntity): Long

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("UPDATE chat_sessions SET lastTimestamp = :timestamp WHERE id = :sessionId")
    suspend fun updateSessionTimestamp(sessionId: Long, timestamp: Long)

    @Query("UPDATE chat_sessions SET title = :title WHERE id = :sessionId")
    suspend fun updateSessionTitle(sessionId: Long, title: String)

    // History methods (filtered by session)
    @Query("SELECT * FROM chat_history WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getChatHistoryBySession(sessionId: Long): List<ChatHistoryEntity>

    @Insert
    suspend fun insertChatHistory(chat: ChatHistoryEntity)

    @Query("DELETE FROM chat_history WHERE sessionId = :sessionId")
    suspend fun clearChatHistoryBySession(sessionId: Long)

    @Query("DELETE FROM chat_history")
    suspend fun clearAll()
}

@Database(entities = [MemoryEntity::class, ChatHistoryEntity::class, ChatSessionEntity::class], version = 2)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ai_companion_db"
                )
                .fallbackToDestructiveMigration() // Simple for MVP, deletes old data on schema change
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
