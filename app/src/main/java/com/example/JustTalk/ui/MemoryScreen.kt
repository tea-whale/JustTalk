package com.example.JustTalk.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryScreen(viewModel: CallViewModel, onBack: () -> Unit) {
    val coroutineScope = rememberCoroutineScope()
    var systemPrompt by remember { mutableStateOf("") }
    var userProfile by remember { mutableStateOf("") }
    var longTermMemory by remember { mutableStateOf("") }

    // Load initial data
    LaunchedEffect(Unit) {
        viewModel.getMemory("system_prompt")?.let { systemPrompt = it.content }
        viewModel.getMemory("user_profile")?.let { userProfile = it.content }
        viewModel.getMemory("long_term")?.let { longTermMemory = it.content }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("记忆与人设管理") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = {
                        coroutineScope.launch {
                            viewModel.saveMemory("system_prompt", systemPrompt)
                            viewModel.saveMemory("user_profile", userProfile)
                            viewModel.saveMemory("long_term", longTermMemory)
                            onBack()
                        }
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
            Text("AI 人设 (System Prompt)", style = MaterialTheme.typography.titleMedium)
            Text("控制 AI 的说话风格、性格和任务目标。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            OutlinedTextField(
                value = systemPrompt,
                onValueChange = { systemPrompt = it },
                modifier = Modifier.fillMaxWidth().height(150.dp),
                placeholder = { Text("例如：你是一个温和耐心的恋人。说话简短，偶尔会吐槽。") }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text("用户基础资料 (Profile Memory)", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = userProfile,
                onValueChange = { userProfile = it },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                placeholder = { Text("例如：我叫小明，是一名大三学生，性格比较内向。") }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text("长期事实 (Long-term Memory)", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = longTermMemory,
                onValueChange = { longTermMemory = it },
                modifier = Modifier.fillMaxWidth().height(200.dp),
                placeholder = { Text("例如：我们一起去过上海。我最喜欢的食物是干锅鸭头。") }
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(
                onClick = {
                    coroutineScope.launch {
                        viewModel.clearHistory()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("清空当前聊天记录")
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
