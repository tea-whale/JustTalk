package com.example.JustTalk.provider

import android.content.Context
import com.example.JustTalk.storage.SettingsManager
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File

class AliyunProvider(private val context: Context, private val settings: SettingsManager) : TTSProvider {
    private val client = HttpClient()

    override suspend fun synthesize(text: String): File {
        // Aliyun TTS requires a Token. Users usually provide a temporary token or we fetch it.
        // For simplicity, we assume the user provides a Token or we use AK/SK if implemented.
        // Standard Aliyun TTS REST API endpoint
        val url = "https://nls-gateway.cn-shanghai.aliyuncs.com/stream/v1/tts"
        
        val body = buildJsonObject {
            put("appkey", settings.aliyunAppKey)
            put("text", text)
            put("format", "mp3")
            put("voice", settings.aliyunVoiceId)
            // Optional parameters
            put("sample_rate", 16000)
            put("volume", 50)
            put("speech_rate", 0)
            put("pitch_rate", 0)
        }

        // Note: Aliyun requires X-NLS-Token header
        val response = client.post(url) {
            header("X-NLS-Token", settings.aliyunAccessKeyId) // Reusing this field as Token for now in UI
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }

        val file = File(context.cacheDir, "aliyun_reply.mp3")
        if (response.status == HttpStatusCode.OK) {
            val bytes = response.readBytes()
            file.writeBytes(bytes)
        } else {
            throw Exception("Aliyun TTS Failed: ${response.status} - ${response.bodyAsText()}")
        }
        return file
    }
}
