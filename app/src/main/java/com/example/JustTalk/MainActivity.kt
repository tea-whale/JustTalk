package com.example.JustTalk

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.JustTalk.provider.AliyunProvider
import com.example.JustTalk.provider.ElevenLabsProvider
import com.example.JustTalk.provider.MiniMaxProvider
import com.example.JustTalk.provider.OpenAIProvider
import com.example.JustTalk.provider.VolcengineProvider
import com.example.JustTalk.provider.XunfeiProvider
import com.example.JustTalk.storage.SettingsManager
import com.example.JustTalk.ui.CallScreen
import com.example.JustTalk.ui.CallViewModel
import com.example.JustTalk.ui.MemoryScreen
import com.example.JustTalk.ui.SessionListScreen
import com.example.JustTalk.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)

        setContent {
            var currentScreen by remember { mutableStateOf("call") }
            val viewModel: CallViewModel = viewModel()
            val settingsManager = remember { SettingsManager(this) }

            // Initialize providers based on settings
            LaunchedEffect(currentScreen) {
                if (currentScreen == "call") {
                    viewModel.llmProvider = OpenAIProvider(settingsManager)
                    viewModel.sttProvider = XunfeiProvider(settingsManager)
                    
                    // Switch TTS Provider based on user selection
                    viewModel.ttsProvider = when (settingsManager.selectedTtsProvider) {
                        "Volcengine" -> VolcengineProvider(applicationContext, settingsManager)
                        "Aliyun" -> AliyunProvider(applicationContext, settingsManager)
                        "ElevenLabs" -> ElevenLabsProvider(applicationContext, settingsManager)
                        else -> MiniMaxProvider(applicationContext, settingsManager)
                    }
                }
            }

            when (currentScreen) {
                "call" -> CallScreen(
                    viewModel = viewModel,
                    onSettingsClick = { currentScreen = "settings" },
                    onMemoryClick = { currentScreen = "memory" },
                    onSessionsClick = { currentScreen = "sessions" }
                )
                "settings" -> SettingsScreen(
                    settingsManager = settingsManager,
                    onBack = { currentScreen = "call" }
                )
                "memory" -> MemoryScreen(
                    viewModel = viewModel,
                    onBack = { currentScreen = "call" }
                )
                "sessions" -> SessionListScreen(
                    viewModel = viewModel,
                    onBack = { currentScreen = "call" },
                    onSessionSelected = { currentScreen = "call" }
                )
            }
        }
    }
}
