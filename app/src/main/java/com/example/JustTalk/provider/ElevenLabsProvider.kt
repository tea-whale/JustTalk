package com.example.JustTalk.provider

import android.content.Context
import com.example.JustTalk.storage.SettingsManager
import io.ktor.client.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

@Serializable
data class ElevenLabsRequest(
    val text: String,
    val model_id: String = "eleven_monolingual_v1",
    val voice_settings: VoiceSettings? = null
)

@Serializable
data class VoiceSettings(
    val stability: Float = 0.5f,
    val similarity_boost: Float = 0.5f
)

class ElevenLabsProvider(private val context: Context, private val settings: SettingsManager) : TTSProvider {
    private val client = HttpClient {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    override suspend fun synthesize(text: String): File {
        val voiceId = settings.elevenLabsVoiceId.ifBlank { "21m00Tcm4TlvDq8ikWAM" } // Default: Rachel
        val url = "https://api.elevenlabs.io/v1/text-to-speech/$voiceId"

        val response = client.post(url) {
            header("xi-api-key", settings.elevenLabsApiKey)
            contentType(ContentType.Application.Json)
            setBody(ElevenLabsRequest(text = text))
        }

        val file = File(context.cacheDir, "eleven_reply.mp3")
        if (response.status == HttpStatusCode.OK) {
            val bytes = response.readBytes()
            file.writeBytes(bytes)
        } else {
            throw Exception("ElevenLabs TTS Failed: ${response.status} - ${response.bodyAsText()}")
        }
        return file
    }

    suspend fun fetchVoices(): List<Pair<String, String>> {
        val url = "https://api.elevenlabs.io/v1/voices"
        return try {
            val response: String = client.get(url) {
                header("xi-api-key", settings.elevenLabsApiKey)
            }.bodyAsText()
            val json = Json.parseToJsonElement(response).jsonObject
            val voices = json["voices"]?.jsonArray ?: return emptyList()
            voices.map { 
                val obj = it.jsonObject
                (obj["name"]?.jsonPrimitive?.content ?: "") to (obj["voice_id"]?.jsonPrimitive?.content ?: "")
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
