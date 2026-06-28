package com.example.JustTalk.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

class AudioManagerHelper(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    /**
     * 配置音频路由
     * 核心逻辑：如果检测到耳机，则关闭扬声器（声音自动流向耳机）；
     * 如果没有耳机，则开启扬声器（方便外放听到 AI 的声音）。
     */
    fun setupAudioRouting() {
        // 使用通话模式，这能让系统更好地处理耳机/扬声器的动态切换
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        
        if (isHeadsetConnected()) {
            // 检测到耳机，关闭扬声器强制输出，Android 系统会自动路由到耳机
            audioManager.isSpeakerphoneOn = false
        } else {
            // 没连耳机，默认开启扬声器
            audioManager.isSpeakerphoneOn = true
        }
    }

    /**
     * 检测耳机连接状态（兼容有线和蓝牙）
     */
    fun isHeadsetConnected(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            devices.any {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            }
        } else {
            @Suppress("DEPRECATION")
            audioManager.isWiredHeadsetOn || audioManager.isBluetoothA2dpOn
        }
    }

    /**
     * 播放结束后恢复默认状态
     */
    fun reset() {
        audioManager.mode = AudioManager.MODE_NORMAL
        audioManager.isSpeakerphoneOn = true
    }
}
