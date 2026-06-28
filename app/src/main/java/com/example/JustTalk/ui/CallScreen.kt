package com.example.JustTalk.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.justtalk.R
import androidx.compose.ui.graphics.graphicsLayer

@Composable
fun CallScreen(
    viewModel: CallViewModel,
    onSettingsClick: () -> Unit,
    onMemoryClick: () -> Unit,
    onSessionsClick: () -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.startTimer()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Background Image (20% Opacity)
        Image(
            painter = painterResource(id = R.drawable.chatgptmage), 
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.2f),
            contentScale = ContentScale.Crop
        )

        // 2. Main Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 会话列表入口
                IconButton(onClick = onSessionsClick) {
                    Icon(Icons.Default.List, contentDescription = "Sessions", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onMemoryClick) {
                    Icon(Icons.Default.Edit, contentDescription = "Memory")
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // 3. AI Avatar (DeepSeek Logo)
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.deepseek),
                    contentDescription = "AI Avatar",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = 0f  
                            translationY = 0f  
                        },
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "你说，我在听",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = when (viewModel.state) {
                    CallState.IDLE -> "等待通话"
                    CallState.LISTENING -> "正在听你说话..."
                    CallState.THINKING -> "正在思考..."
                    CallState.REPLYING -> "正在回复..."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Display recognized text and reply text with visibility enhancements
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.6f), MaterialTheme.shapes.medium)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (viewModel.recognizedText.isNotEmpty()) {
                    Text(
                        text = "你: ${viewModel.recognizedText}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Black
                    )
                }
                if (viewModel.replyText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "AI: ${viewModel.replyText}",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 24.sp
                        ),
                        color = Color(0xFF1A237E)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = formatDuration(viewModel.durationSeconds),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(32.dp))

            if (viewModel.state != CallState.IDLE) {
                WaveformAnimation()
            }

            Spacer(modifier = Modifier.weight(1f))

            // Call Button
            Button(
                onClick = {
                    if (viewModel.state == CallState.LISTENING) {
                        viewModel.stopListening()
                    } else {
                        viewModel.startListening()
                    }
                },
                modifier = Modifier.size(100.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (viewModel.state == CallState.LISTENING) Color.Red else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (viewModel.state == CallState.LISTENING) "停止" else "开始", color = Color.White)
            }
            
            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
fun WaveformAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    Row(
        modifier = Modifier.height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(5) { index ->
            val heightScale by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(400 + index * 100, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ), label = "height"
            )
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight(heightScale)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
        }
    }
}

fun formatDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}
