package com.example.JustTalk.storage

import android.content.Context
import android.content.SharedPreferences

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("ai_settings", Context.MODE_PRIVATE)

    // LLM
    var llmBaseUrl: String
        get() = prefs.getString("llm_base_url", "https://api.openai.com/v1/") ?: ""
        set(value) = prefs.edit().putString("llm_base_url", value).apply()

    var llmApiKey: String
        get() = prefs.getString("llm_api_key", "") ?: ""
        set(value) = prefs.edit().putString("llm_api_key", value).apply()

    var llmModel: String
        get() = prefs.getString("llm_model", "gpt-3.5-turbo") ?: ""
        set(value) = prefs.edit().putString("llm_model", value).apply()

    // STT (Xunfei)
    var xunfeiAppId: String
        get() = prefs.getString("xf_app_id", "") ?: ""
        set(value) = prefs.edit().putString("xf_app_id", value).apply()

    var xunfeiApiKey: String
        get() = prefs.getString("xf_api_key", "") ?: ""
        set(value) = prefs.edit().putString("xf_api_key", value).apply()

    var xunfeiApiSecret: String
        get() = prefs.getString("xf_api_secret", "") ?: ""
        set(value) = prefs.edit().putString("xf_api_secret", value).apply()

    // TTS Selection
    var selectedTtsProvider: String
        get() = prefs.getString("selected_tts_provider", "MiniMax") ?: "MiniMax"
        set(value) = prefs.edit().putString("selected_tts_provider", value).apply()

    // MiniMax TTS
    var minimaxApiKey: String
        get() = prefs.getString("minimax_api_key", "") ?: ""
        set(value) = prefs.edit().putString("minimax_api_key", value).apply()

    var minimaxGroupId: String
        get() = prefs.getString("minimax_group_id", "") ?: ""
        set(value) = prefs.edit().putString("minimax_group_id", value).apply()

    var minimaxVoiceId: String
        get() = prefs.getString("minimax_voice_id", "male-qn-qingxin") ?: ""
        set(value) = prefs.edit().putString("minimax_voice_id", value).apply()

    // Volcengine TTS (火山引擎)
    var volcAppId: String
        get() = prefs.getString("volc_app_id", "") ?: ""
        set(value) = prefs.edit().putString("volc_app_id", value).apply()

    var volcAccessToken: String
        get() = prefs.getString("volc_access_token", "") ?: ""
        set(value) = prefs.edit().putString("volc_access_token", value).apply()

    var volcClusterId: String
        get() = prefs.getString("volc_cluster_id", "volcano_tts") ?: ""
        set(value) = prefs.edit().putString("volc_cluster_id", value).apply()

    var volcVoiceId: String
        get() = prefs.getString("volc_voice_id", "zh_female_shuangmawei_moon_bigtts") ?: ""
        set(value) = prefs.edit().putString("volc_voice_id", value).apply()

    // Aliyun TTS (阿里智能云)
    var aliyunAppKey: String
        get() = prefs.getString("aliyun_app_key", "") ?: ""
        set(value) = prefs.edit().putString("aliyun_app_key", value).apply()

    var aliyunAccessKeyId: String
        get() = prefs.getString("aliyun_ak_id", "") ?: ""
        set(value) = prefs.edit().putString("aliyun_ak_id", value).apply()

    var aliyunAccessKeySecret: String
        get() = prefs.getString("aliyun_ak_secret", "") ?: ""
        set(value) = prefs.edit().putString("aliyun_ak_secret", value).apply()

    var aliyunVoiceId: String
        get() = prefs.getString("aliyun_voice_id", "xiaoyun") ?: ""
        set(value) = prefs.edit().putString("aliyun_voice_id", value).apply()

    // ElevenLabs TTS
    var elevenLabsApiKey: String
        get() = prefs.getString("eleven_labs_api_key", "") ?: ""
        set(value) = prefs.edit().putString("eleven_labs_api_key", value).apply()

    var elevenLabsVoiceId: String
        get() = prefs.getString("eleven_labs_voice_id", "") ?: ""
        set(value) = prefs.edit().putString("eleven_labs_voice_id", value).apply()
}
