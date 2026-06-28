package com.example.JustTalk.provider

import android.content.Context
import android.util.Base64
import com.example.JustTalk.storage.SettingsManager
import io.ktor.client.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.*
import java.io.File
import java.util.*

class VolcengineProvider(private val context: Context, private val settings: SettingsManager) : TTSProvider {
    private val client = HttpClient {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    override suspend fun synthesize(text: String): File {
        val url = "https://openspeech.bytedance.com/api/v1/tts"
        val body = buildJsonObject {
            put("app", buildJsonObject {
                put("appid", settings.volcAppId)
                put("token", settings.volcAccessToken)
                put("cluster", settings.volcClusterId)
            })
            put("user", buildJsonObject {
                put("uid", "android_user")
            })
            put("audio", buildJsonObject {
                put("voice_type", settings.volcVoiceId)
                put("encoding", "mp3")
                put("speed_ratio", 1.0)
                put("volume_ratio", 1.0)
                put("pitch_ratio", 1.0)
            })
            put("request", buildJsonObject {
                put("reqid", UUID.randomUUID().toString())
                put("text", text)
                put("text_type", "plain")
                put("operation", "query")
            })
        }

        val response = client.post(url) {
            header(HttpHeaders.Authorization, "Bearer; ${settings.volcAccessToken}")
            contentType(ContentType.Application.Json)
            setBody(body)
        }

        val file = File(context.cacheDir, "volc_reply.mp3")
        if (response.status == HttpStatusCode.OK) {
            val responseJson = Json.parseToJsonElement(response.bodyAsText()).jsonObject
            val data = responseJson["data"]?.jsonObject?.get("audio")?.jsonPrimitive?.content
            if (data != null) {
                val bytes = Base64.decode(data, Base64.DEFAULT)
                file.writeBytes(bytes)
            } else {
                throw Exception("Volcengine TTS Error: No audio data in response")
            }
        } else {
            throw Exception("Volcengine TTS Failed: ${response.status} - ${response.bodyAsText()}")
        }
        return file
    }
}
