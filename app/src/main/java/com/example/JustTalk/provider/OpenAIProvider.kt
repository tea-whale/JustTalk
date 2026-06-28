package com.example.JustTalk.provider

import com.example.JustTalk.storage.SettingsManager
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class OpenAIRequest(
    val model: String,
    val messages: List<ChatMessage>
)

@Serializable
data class OpenAIResponse(
    val choices: List<Choice>
)

@Serializable
data class Choice(
    val message: ChatMessage
)

class OpenAIProvider(private val settings: SettingsManager) : LLMProvider {
    private val client = HttpClient {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    override suspend fun chat(history: List<ChatMessage>): String {
        return try {
            val response: OpenAIResponse = client.post(settings.llmBaseUrl + "chat/completions") {
                header(HttpHeaders.Authorization, "Bearer ${settings.llmApiKey}")
                contentType(ContentType.Application.Json)
                setBody(OpenAIRequest(model = settings.llmModel, messages = history))
            }.body()
            response.choices.firstOrNull()?.message?.content ?: "AI 未返回内容"
        } catch (e: Exception) {
            e.printStackTrace()
            "请求失败: ${e.message}"
        }
    }
}
