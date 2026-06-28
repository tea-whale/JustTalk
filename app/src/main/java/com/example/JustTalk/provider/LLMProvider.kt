package com.example.JustTalk.provider

import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(val role: String, val content: String)

interface LLMProvider {
    suspend fun chat(history: List<ChatMessage>): String
}
