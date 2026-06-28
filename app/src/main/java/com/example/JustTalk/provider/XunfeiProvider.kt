package com.example.JustTalk.provider

import android.util.Base64
import android.util.Log
import com.example.JustTalk.storage.SettingsManager
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
private data class BaiduTokenResponse(val access_token: String)

@Serializable
private data class BaiduAsrResponse(
    val err_no: Int,
    val err_msg: String,
    val result: List<String>? = null
)

class XunfeiProvider(private val settings: SettingsManager) : STTProvider {
    private val client = HttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    private val apiKey: String get() = settings.xunfeiApiKey
    private val secretKey: String get() = settings.xunfeiApiSecret

    private suspend fun getBaiduToken(): String {
        if (apiKey.isBlank() || secretKey.isBlank()) {
            Log.e("Xunfei", "百度 API Key 或 Secret Key 未填写")
            return ""
        }

        val url = "https://aip.baidubce.com/oauth/2.0/token?" +
                "grant_type=client_credentials&" +
                "client_id=$apiKey&" +
                "client_secret=$secretKey"

        return try {
            val response = client.get(url)
            val tokenResp = json.decodeFromString<BaiduTokenResponse>(response.bodyAsText())
            Log.d("Xunfei", "获取百度 Token 成功")
            tokenResp.access_token
        } catch (e: Exception) {
            Log.e("Xunfei", "获取 Token 失败: ${e.message}")
            ""
        }
    }

    override suspend fun recognize(audioFile: File): String {
        Log.d("Xunfei", "===== 开始语音识别 =====")

        val token = getBaiduToken()
        if (token.isBlank()) {
            Log.e("Xunfei", "Token 为空")
            return ""
        }

        val audioBytes = audioFile.readBytes()
        if (audioBytes.isEmpty()) {
            Log.e("Xunfei", "音频文件为空")
            return ""
        }

        val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)

        // 🚀 手动构建 JSON 字符串，不用序列化器
        val jsonBody = """
            {
                "format": "wav",
                "rate": 16000,
                "channel": 1,
                "cuid": "android_app",
                "token": "$token",
                "speech": "$base64Audio",
                "len": ${audioBytes.size}
            }
        """.trimIndent()

        return try {
            val response = client.post("https://vop.baidu.com/server_api") {
                contentType(ContentType.Application.Json)
                setBody(jsonBody)   // 直接传字符串，不经过序列化器
            }

            val responseText = response.bodyAsText()
            Log.d("Xunfei", "百度响应: $responseText")

            val asrResponse = json.decodeFromString<BaiduAsrResponse>(responseText)
            if (asrResponse.err_no == 0) {
                asrResponse.result?.firstOrNull() ?: ""
            } else {
                Log.e("Xunfei", "识别失败: ${asrResponse.err_msg}")
                ""
            }
        } catch (e: Exception) {
            Log.e("Xunfei", "请求异常: ${e.message}")
            ""
        }
    }
}