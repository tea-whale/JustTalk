package com.example.JustTalk.provider

import android.content.Context
import android.util.Log
import com.example.JustTalk.storage.SettingsManager
import io.ktor.client.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

// ---------- 数据类（完全匹配 webui 成功的参数） ----------
@Serializable
data class MiniMaxTTSRequest(
    val model: String = "speech-02-hd",          // 使用 HD 模型（音质更好）
    val text: String,
    val voice_setting: VoiceSetting,
    val audio_setting: AudioSetting = AudioSetting(),
    val output_format: String = "hex",           // 明确返回十六进制
    val stream: Boolean = false                  // 禁用流式
)

@Serializable
data class VoiceSetting(
    val voice_id: String,
    val speed: Float = 1.0f,
    val vol: Float = 1.0f,
    val pitch: Int = 0
)

@Serializable
data class AudioSetting(
    val sample_rate: Int = 32000,
    val bitrate: Int = 128000,
    val format: String = "mp3",
    val channel: Int = 1
)

@Serializable
data class MiniMaxTTSResponse(
    val base_resp: BaseResp,
    val data: AudioData? = null
)

@Serializable
data class AudioData(
    val audio: String? = null   // 十六进制编码的音频数据
)

@Serializable
data class BaseResp(
    val status_code: Int,
    val status_msg: String
)

// ---------- Provider 实现 ----------
class MiniMaxProvider(private val context: Context, private val settings: SettingsManager) : TTSProvider {
    private val client = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
                isLenient = true
            })
        }
    }

    override suspend fun synthesize(text: String): File {
        val groupId = settings.minimaxGroupId
        val apiKey = settings.minimaxApiKey
        val voiceId = settings.minimaxVoiceId

        Log.d("MiniMax", "开始TTS合成: text='$text', groupId=$groupId, voiceId=$voiceId")

        val url = "https://api.minimax.chat/v1/t2a_v2?GroupId=$groupId"

        val response = client.post(url) {
            header(HttpHeaders.Authorization, "Bearer $apiKey")
            contentType(ContentType.Application.Json)

            setBody(MiniMaxTTSRequest(
                text = text,
                voice_setting = VoiceSetting(
                    voice_id = "Chinese (Mandarin)_Reliable_Executive",
                    speed = 1.0f,
                    vol = 1.0f,
                    pitch = 0
                )
            ))
        }

        val bodyText = response.bodyAsText()
        Log.d("MiniMax", "API响应: $bodyText")

        // 解析 JSON
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            isLenient = true
        }
        val ttsResponse = json.decodeFromString<MiniMaxTTSResponse>(bodyText)   // ← 这里定义了 ttsResponse

        // 检查状态码
        if (ttsResponse.base_resp.status_code != 0) {
            throw Exception("MiniMax API错误: ${ttsResponse.base_resp.status_code} - ${ttsResponse.base_resp.status_msg}")
        }

        // 获取十六进制音频数据
        val hexData = ttsResponse.data?.audio ?: throw Exception("响应中没有音频数据")
        Log.d("MiniMax", "收到 hex 数据长度: ${hexData.length} 字符")

        // 将十六进制字符串转为字节数组
        val audioBytes = hexToBytes(hexData)
        Log.d("MiniMax", "解码后音频大小: ${audioBytes.size} 字节")

        // 保存为 MP3 文件（根据 audio_setting 里的 format，这里是 mp3）
        val audioFile = File(context.cacheDir, "tts_${System.currentTimeMillis()}.mp3")
        FileOutputStream(audioFile).use { it.write(audioBytes) }

        Log.d("MiniMax", "音频已保存: ${audioFile.absolutePath}, 大小=${audioBytes.size} 字节")

        return audioFile
    }

    // 辅助函数：十六进制字符串转 ByteArray
    private fun hexToBytes(hex: String): ByteArray {
        return hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
}