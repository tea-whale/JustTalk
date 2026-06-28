package com.example.JustTalk.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.JustTalk.audio.PCMPlayer
import com.example.JustTalk.audio.Recorder
import com.example.JustTalk.provider.ChatMessage
import com.example.JustTalk.provider.LLMProvider
import com.example.JustTalk.provider.STTProvider
import com.example.JustTalk.provider.TTSProvider
import com.example.JustTalk.storage.AppDatabase
import com.example.JustTalk.storage.ChatHistoryEntity
import com.example.JustTalk.storage.ChatSessionEntity
import com.example.JustTalk.storage.MemoryEntity
import com.example.JustTalk.storage.MemoryManager
import com.example.JustTalk.storage.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

enum class CallState {
    IDLE, LISTENING, THINKING, REPLYING
}

class CallViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = SettingsManager(application)
    private val db = AppDatabase.getDatabase(application)
    private val recorder = Recorder()
    // 关键修复：传入 application context
    private val pcmPlayer = PCMPlayer(application)
    private val memoryManager = MemoryManager(application)

    var llmProvider: LLMProvider? = null
    var sttProvider: STTProvider? = null
    var ttsProvider: TTSProvider? = null

    var state by mutableStateOf(CallState.IDLE)
    var durationSeconds by mutableStateOf(0)
    private var timerJob: Job? = null

    var recognizedText by mutableStateOf("")
    var replyText by mutableStateOf("")

    // Session Management
    var currentSessionId by mutableStateOf(0L)
    var sessions by mutableStateOf<List<ChatSessionEntity>>(emptyList())

    private val audioFile = File(application.cacheDir, "record.pcm")

    init {
        loadSessions()
    }

    fun loadSessions() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = db.memoryDao().getAllSessions()
            sessions = list
            if (currentSessionId == -1L && list.isNotEmpty()) {
                currentSessionId = list.first().id
            } else if (list.isEmpty()) {
                createNewSession("新对话")
            }
        }
    }

    fun createNewSession(title: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val newId = db.memoryDao().insertSession(ChatSessionEntity(title = title))
            currentSessionId = newId
            loadSessions()
            recognizedText = ""
            replyText = ""
        }
    }

    fun switchSession(sessionId: Long) {
        currentSessionId = sessionId
        recognizedText = ""
        replyText = ""
        viewModelScope.launch(Dispatchers.IO) {
            val history = db.memoryDao().getChatHistoryBySession(sessionId)
            if (history.isNotEmpty()) {
                val lastAi = history.lastOrNull { it.role == "assistant" }
                val lastUser = history.lastOrNull { it.role == "user" }
                replyText = lastAi?.content ?: ""
                recognizedText = lastUser?.content ?: ""
            }
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.memoryDao().deleteSession(sessionId)
            db.memoryDao().clearChatHistoryBySession(sessionId)
            if (currentSessionId == sessionId) {
                currentSessionId = -1L
            }
            loadSessions()
        }
    }
    /**
     * 清空当前会话的聊天记录
     */
    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            if (currentSessionId != -1L) {
                // 删除当前会话下的所有历史消息
                db.memoryDao().clearChatHistoryBySession(currentSessionId)
                // 同时清空屏幕显示的文字
                recognizedText = ""
                replyText = ""
                // 可选：刷新会话列表（更新时间戳等）
                loadSessions()
            }
        }
    }

    fun startTimer() {
        timerJob?.cancel()
        durationSeconds = 0
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                durationSeconds++
            }
        }
    }

    fun startListening() {
        recognizedText = ""
        replyText = ""
        state = CallState.LISTENING
        recorder.start(audioFile)
    }

    fun stopListening() {
        recorder.stop()
        processVoice()
    }

    private fun processVoice() {
        if (currentSessionId == -1L) return

        viewModelScope.launch(Dispatchers.IO) {
            state = CallState.THINKING
            
            val userText = sttProvider?.recognize(audioFile) ?: ""
            if (userText.isBlank()) {
                recognizedText = "（未听清，请重试）"
                state = CallState.IDLE
                return@launch
            }

            recognizedText = userText
            
            val currentSession = sessions.find { it.id == currentSessionId }
            if (currentSession?.title == "新对话") {
                val newTitle = if (userText.length > 10) userText.take(10) + "..." else userText
                db.memoryDao().updateSessionTitle(currentSessionId, newTitle)
                loadSessions()
            }

            db.memoryDao().insertChatHistory(
                ChatHistoryEntity(
                    sessionId = currentSessionId,
                    role = "user",
                    content = userText
                )
            )

            val systemPrompt = memoryManager.getSystemPrompt()
            val historyEntities = db.memoryDao().getChatHistoryBySession(currentSessionId)
            
            val messages = mutableListOf<ChatMessage>()
            messages.add(ChatMessage(role = "system", content = systemPrompt))
            messages.addAll(historyEntities.map { ChatMessage(it.role, it.content) })

            val aiReply = llmProvider?.chat(messages) ?: "抱歉，我走神了。"
            
            replyText = aiReply
            db.memoryDao().insertChatHistory(
                ChatHistoryEntity(
                    sessionId = currentSessionId,
                    role = "assistant",
                    content = aiReply
                )
            )
            db.memoryDao().updateSessionTimestamp(currentSessionId, System.currentTimeMillis())

            state = CallState.REPLYING
            val ttsFile = ttsProvider?.synthesize(aiReply)

            if (ttsFile != null) {
                pcmPlayer.playPCMFile(ttsFile, 24000)
                state = CallState.IDLE
            } else {
                state = CallState.IDLE
            }
        }
    }

    suspend fun getMemory(key: String): MemoryEntity? = db.memoryDao().getMemory(key)

    fun saveMemory(key: String, content: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.memoryDao().insertMemory(MemoryEntity(key, content))
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        recorder.stop()
        pcmPlayer.stop()
    }
}
