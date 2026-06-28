package com.example.JustTalk.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.util.Log
import java.io.File
import java.io.FileInputStream

class PCMPlayer(context: Context) {
    private var audioTrack: AudioTrack? = null
    private val audioManagerHelper = AudioManagerHelper(context)

    fun playPCMFile(file: File, sampleRate: Int = 24000) {
        // 配置音频路由（耳机/扬声器切换）
        audioManagerHelper.setupAudioRouting()

        Log.d("PCMPlayer", "===== 进入 playPCMFile =====")
        Log.d("PCMPlayer", "文件路径: ${file.absolutePath}")
        Log.d("PCMPlayer", "文件大小: ${file.length()} 字节")

        // 还原你调好的读取头部和校验逻辑
        val headerBytes: ByteArray = try {
            val allBytes = FileInputStream(file).use { it.readBytes() }
            allBytes.sliceArray(0 until Math.min(16, allBytes.size))
        } catch (e: Exception) {
            Log.e("PCMPlayer", "读取头部失败: ${e.message}")
            ByteArray(0)
        }

        // 还原你调好的 Hex Log 打印
        val hexBuilder = StringBuilder()
        var i = 0
        while (i < headerBytes.size) {
            hexBuilder.append(String.format("%02x ", headerBytes[i]))
            i++
        }
        val headerHex = hexBuilder.toString().trim()
        Log.d("PCMPlayer", "文件头部16字节(hex): $headerHex")

        // 还原你调好的 ASCII Log 打印
        val asciiBuilder = StringBuilder()
        i = 0
        while (i < headerBytes.size) {
            val b = headerBytes[i]
            asciiBuilder.append(if (b >= 32 && b <= 126) b.toChar() else '.')
            i++
        }
        Log.d("PCMPlayer", "头部ASCII: $asciiBuilder")

        // 检查是否是 MP3（ID3 头）
        if (headerBytes.size >= 3 &&
            headerBytes[0] == 0x49.toByte() &&
            headerBytes[1] == 0x44.toByte() &&
            headerBytes[2] == 0x33.toByte()) {
            Log.w("PCMPlayer", "检测到 ID3 头，文件是 MP3 格式，使用 MediaPlayer 播放")
            playWithMediaPlayer(file)
            return
        }

        // 当作 PCM 播放 - 严格还原你调好的 AudioTrack 配置参数
        try {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA) // 还原回 USAGE_MEDIA
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            val audioFormat = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val bufferSize = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (bufferSize <= 0) {
                Log.e("PCMPlayer", "无效的 bufferSize: $bufferSize")
                audioManagerHelper.reset()
                return
            }

            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(audioAttributes)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(bufferSize * 2) // 还原回 bufferSize * 2
                .build()

            audioTrack?.play()

            val inputStream = FileInputStream(file)
            val buffer = ByteArray(4096)
            var bytesRead: Int
            var totalWritten = 0
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                audioTrack?.write(buffer, 0, bytesRead)
                totalWritten += bytesRead
            }
            inputStream.close()
            Log.d("PCMPlayer", "总共写入 PCM 数据: $totalWritten 字节")

            audioTrack?.stop()
            audioTrack?.release()
            audioTrack = null

            Log.d("PCMPlayer", "PCM 播放完成")

        } catch (e: Exception) {
            Log.e("PCMPlayer", "PCM 播放失败: ${e.message}")
            e.printStackTrace()
        } finally {
            // 播放结束恢复音频模式
            audioManagerHelper.reset()
        }
    }

    private fun playWithMediaPlayer(file: File) {
        try {
            val mediaPlayer = MediaPlayer()
            // 为 MediaPlayer 也设置同样的 AudioAttributes
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mediaPlayer.setDataSource(file.absolutePath)
            mediaPlayer.prepare()
            mediaPlayer.start()
            mediaPlayer.setOnCompletionListener {
                it.release()
                Log.d("PCMPlayer", "MediaPlayer 播放完成")
                audioManagerHelper.reset()
            }
            mediaPlayer.setOnErrorListener { _, what, extra ->
                Log.e("PCMPlayer", "MediaPlayer 错误: what=$what, extra=$extra")
                mediaPlayer.release()
                audioManagerHelper.reset()
                true
            }
        } catch (e: Exception) {
            Log.e("PCMPlayer", "MediaPlayer 播放失败: ${e.message}")
            e.printStackTrace()
            audioManagerHelper.reset()
        }
    }

    fun stop() {
        audioTrack?.stop()
        audioTrack?.release()
        audioTrack = null
        audioManagerHelper.reset()
    }
}
