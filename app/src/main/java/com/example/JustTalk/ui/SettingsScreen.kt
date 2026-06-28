package com.example.JustTalk.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.JustTalk.storage.SettingsManager
import kotlinx.coroutines.launch
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.serialization.json.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settingsManager: SettingsManager, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    
    // LLM States
    var llmBaseUrl by remember { mutableStateOf(settingsManager.llmBaseUrl) }
    var llmApiKey by remember { mutableStateOf(settingsManager.llmApiKey) }
    var llmModel by remember { mutableStateOf(settingsManager.llmModel) }
    var availableModels by remember { mutableStateOf<List<String>>(listOf(llmModel)) }

    // STT States
    var xfAppId by remember { mutableStateOf(settingsManager.xunfeiAppId) }
    var xfApiKey by remember { mutableStateOf(settingsManager.xunfeiApiKey) }
    var xfApiSecret by remember { mutableStateOf(settingsManager.xunfeiApiSecret) }

    // TTS Selection
    var selectedTtsProvider by remember { mutableStateOf(settingsManager.selectedTtsProvider) }
    val ttsProviders = listOf("MiniMax", "Volcengine", "Aliyun", "ElevenLabs")

    // MiniMax States
    var mmApiKey by remember { mutableStateOf(settingsManager.minimaxApiKey) }
    var mmGroupId by remember { mutableStateOf(settingsManager.minimaxGroupId) }
    var mmVoiceId by remember { mutableStateOf(settingsManager.minimaxVoiceId) }

    // Volcengine States
    var volcAppId by remember { mutableStateOf(settingsManager.volcAppId) }
    var volcAccessToken by remember { mutableStateOf(settingsManager.volcAccessToken) }
    var volcClusterId by remember { mutableStateOf(settingsManager.volcClusterId) }
    var volcVoiceId by remember { mutableStateOf(settingsManager.volcVoiceId) }

    // Aliyun States
    var aliyunAppKey by remember { mutableStateOf(settingsManager.aliyunAppKey) }
    var aliyunToken by remember { mutableStateOf(settingsManager.aliyunAccessKeyId) } // Reusing this for Token
    var aliyunVoiceId by remember { mutableStateOf(settingsManager.aliyunVoiceId) }

    // ElevenLabs States
    var elApiKey by remember { mutableStateOf(settingsManager.elevenLabsApiKey) }
    var elVoiceId by remember { mutableStateOf(settingsManager.elevenLabsVoiceId) }
    var elAvailableVoices by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                actions = {
                    TextButton(onClick = {
                        settingsManager.llmBaseUrl = llmBaseUrl
                        settingsManager.llmApiKey = llmApiKey
                        settingsManager.llmModel = llmModel
                        settingsManager.xunfeiAppId = xfAppId
                        settingsManager.xunfeiApiKey = xfApiKey
                        settingsManager.xunfeiApiSecret = xfApiSecret
                        settingsManager.selectedTtsProvider = selectedTtsProvider
                        settingsManager.minimaxApiKey = mmApiKey
                        settingsManager.minimaxGroupId = mmGroupId
                        settingsManager.minimaxVoiceId = mmVoiceId
                        settingsManager.volcAppId = volcAppId
                        settingsManager.volcAccessToken = volcAccessToken
                        settingsManager.volcClusterId = volcClusterId
                        settingsManager.volcVoiceId = volcVoiceId
                        settingsManager.aliyunAppKey = aliyunAppKey
                        settingsManager.aliyunAccessKeyId = aliyunToken
                        settingsManager.aliyunVoiceId = aliyunVoiceId
                        settingsManager.elevenLabsApiKey = elApiKey
                        settingsManager.elevenLabsVoiceId = elVoiceId
                        onBack()
                    }) {
                        Text("保存")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            SectionTitle("大模型 (OpenAI Compatible)")
            OutlinedTextField(value = llmBaseUrl, onValueChange = { llmBaseUrl = it }, label = { Text("Base URL") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = llmApiKey, onValueChange = { llmApiKey = it }, label = { Text("API Key") }, modifier = Modifier.fillMaxWidth())
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = llmModel, onValueChange = { llmModel = it }, label = { Text("Model") }, modifier = Modifier.weight(1f))
                Button(onClick = {
                    scope.launch {
                        try {
                            val client = HttpClient()
                            val response: String = client.get(llmBaseUrl + "models") {
                                header("Authorization", "Bearer $llmApiKey")
                            }.bodyAsText()
                            val json = Json.parseToJsonElement(response).jsonObject
                            val models = json["data"]?.jsonArray?.map { it.jsonObject["id"]?.jsonPrimitive?.content ?: "" } ?: emptyList()
                            if (models.isNotEmpty()) availableModels = models
                        } catch (e: Exception) { e.printStackTrace() }
                    }
                }) { Text("获取") }
            }
            
            if (availableModels.size > 1) {
                var expanded by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { expanded = true }) { Text("选择已获取的模型: $llmModel") }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        availableModels.forEach { model ->
                            DropdownMenuItem(text = { Text(model) }, onClick = { llmModel = model; expanded = false })
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SectionTitle("TTS 供应商选择")
            var ttsExpanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { ttsExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("当前: $selectedTtsProvider")
                }
                DropdownMenu(expanded = ttsExpanded, onDismissRequest = { ttsExpanded = false }) {
                    ttsProviders.forEach { provider ->
                        DropdownMenuItem(text = { Text(provider) }, onClick = { selectedTtsProvider = provider; ttsExpanded = false })
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedTtsProvider) {
                "MiniMax" -> {
                    SectionTitle("MiniMax 配置")
                    OutlinedTextField(value = mmApiKey, onValueChange = { mmApiKey = it }, label = { Text("API Key") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mmGroupId, onValueChange = { mmGroupId = it }, label = { Text("Group ID") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mmVoiceId, onValueChange = { mmVoiceId = it }, label = { Text("Voice ID") }, modifier = Modifier.fillMaxWidth())
                }
                "Volcengine" -> {
                    SectionTitle("火山引擎 配置")
                    OutlinedTextField(value = volcAppId, onValueChange = { volcAppId = it }, label = { Text("AppID") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = volcAccessToken, onValueChange = { volcAccessToken = it }, label = { Text("Access Token") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = volcClusterId, onValueChange = { volcClusterId = it }, label = { Text("Cluster ID") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = volcVoiceId, onValueChange = { volcVoiceId = it }, label = { Text("Voice ID") }, modifier = Modifier.fillMaxWidth())
                }
                "Aliyun" -> {
                    SectionTitle("阿里智能云 配置")
                    OutlinedTextField(value = aliyunAppKey, onValueChange = { aliyunAppKey = it }, label = { Text("App Key") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = aliyunToken, onValueChange = { aliyunToken = it }, label = { Text("Token") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = aliyunVoiceId, onValueChange = { aliyunVoiceId = it }, label = { Text("Voice ID") }, modifier = Modifier.fillMaxWidth())
                }
                "ElevenLabs" -> {
                    SectionTitle("ElevenLabs 配置")
                    OutlinedTextField(value = elApiKey, onValueChange = { elApiKey = it }, label = { Text("API Key") }, modifier = Modifier.fillMaxWidth())
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = elVoiceId, onValueChange = { elVoiceId = it }, label = { Text("Voice ID") }, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            scope.launch {
                                try {
                                    val client = HttpClient()
                                    val response: String = client.get("https://api.elevenlabs.io/v1/voices") {
                                        header("xi-api-key", elApiKey)
                                    }.bodyAsText()
                                    val json = Json.parseToJsonElement(response).jsonObject
                                    val voiceList = json["voices"]?.jsonArray?.map { element ->
                                        val obj = element.jsonObject
                                        val name = obj["name"]?.jsonPrimitive?.content ?: ""
                                        val id = obj["voice_id"]?.jsonPrimitive?.content ?: ""
                                        Pair(name, id)
                                    } ?: emptyList()
                                    elAvailableVoices = voiceList
                                } catch (e: Exception) { e.printStackTrace() }
                            }
                        }) { Text("获取声音") }
                    }

                    if (elAvailableVoices.isNotEmpty()) {
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            TextButton(onClick = { expanded = true }) { Text("选择声音: $elVoiceId") }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                elAvailableVoices.forEach { (name, id) ->
                                    DropdownMenuItem(text = { Text("$name ($id)") }, onClick = { elVoiceId = id; expanded = false })
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SectionTitle("讯飞语音识别 (STT)")
            OutlinedTextField(value = xfAppId, onValueChange = { xfAppId = it }, label = { Text("APPID") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = xfApiKey, onValueChange = { xfApiKey = it }, label = { Text("APIKey") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = xfApiSecret, onValueChange = { xfApiSecret = it }, label = { Text("APISecret") }, modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}
