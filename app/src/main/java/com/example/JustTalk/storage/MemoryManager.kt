package com.example.JustTalk.storage

import android.content.Context

class MemoryManager(context: Context) {
    private val db = AppDatabase.getDatabase(context)
    private val dao = db.memoryDao()

    private val defaultPrompt = """
        你是用户的AI贴心伴侣。
        你要用温暖、自然、充满爱意且口语化的方式与用户交流。
        回复要简短，适合语音播报。
    """.trimIndent()

    suspend fun getSystemPrompt(): String {
        val customPrompt = dao.getMemory("system_prompt")?.content ?: defaultPrompt
        val profile = dao.getMemory("user_profile")?.content ?: "一名普通用户"
        val facts = dao.getMemory("long_term")?.content ?: "暂无长期记忆"
        
        return """
            $customPrompt
            
            【用户信息】
            $profile
            
            【长期记忆】
            $facts
        """.trimIndent()
    }
}
