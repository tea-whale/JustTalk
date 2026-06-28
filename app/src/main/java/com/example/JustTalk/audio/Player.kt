package com.example.JustTalk.audio

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import java.io.File

class Player(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null

    fun play(file: File, onComplete: () -> Unit) {
        try {
            // 释放旧的播放器
            release()

            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                start()

                setOnCompletionListener {
                    Log.d("Player", "播放完成")
                    release()
                    onComplete()
                }

                setOnErrorListener { _, what, extra ->
                    Log.e("Player", "播放错误: what=$what, extra=$extra")
                    release()
                    onComplete()
                    true
                }
            }

            Log.d("Player", "开始播放: ${file.absolutePath}")
        } catch (e: Exception) {
            Log.e("Player", "播放异常: ${e.message}")
            e.printStackTrace()
            onComplete()
        }
    }

    fun stop() {
        release()
    }

    private fun release() {
        mediaPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (_: Exception) {}
            mediaPlayer = null
        }
    }
}