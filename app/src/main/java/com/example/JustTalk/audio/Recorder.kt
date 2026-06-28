package com.example.JustTalk.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class Recorder {
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var tempPcmFile: File? = null
    private var targetFile: File? = null

    @SuppressLint("MissingPermission")
    fun start(outputFile: File) {
        targetFile = outputFile
        val cacheDir = outputFile.parentFile ?: return
        tempPcmFile = File(cacheDir, "temp_record_${System.currentTimeMillis()}.pcm")
        tempPcmFile?.deleteOnExit()

        val sampleRate = 16000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            audioFormat,
            bufferSize
        )

        isRecording = true
        audioRecord?.startRecording()
        Log.d("Recorder", "开始录音，bufferSize=$bufferSize")

        GlobalScope.launch(Dispatchers.IO) {
            val os = FileOutputStream(tempPcmFile)
            val data = ByteArray(bufferSize)
            var totalBytes = 0L
            while (isRecording) {
                val read = audioRecord?.read(data, 0, bufferSize) ?: 0
                if (read > 0) {
                    os.write(data, 0, read)
                    totalBytes += read
                }
            }
            os.close()
            Log.d("Recorder", "录音结束，PCM总大小=$totalBytes 字节")
        }
    }

    fun stop() {
        isRecording = false
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null

        val tempPcm = tempPcmFile ?: return
        val target = targetFile ?: return
        if (!tempPcm.exists()) {
            Log.e("Recorder", "临时PCM文件不存在")
            return
        }

        // 将 PCM 转成 WAV
        createWavFile(tempPcm, target)
        Log.d("Recorder", "WAV文件已生成: ${target.absolutePath}, 大小=${target.length()} 字节")
        tempPcm.delete()
    }

    private fun createWavFile(pcmFile: File, wavFile: File) {
        val pcmData = FileInputStream(pcmFile).use { it.readBytes() }
        val sampleRate = 16000
        val channels = 1
        val bitDepth = 16
        val byteRate = sampleRate * channels * bitDepth / 8
        val dataSize = pcmData.size
        val totalSize = 36 + dataSize

        FileOutputStream(wavFile).use { os ->
            os.write("RIFF".toByteArray())
            os.write(intToByteArray(totalSize))
            os.write("WAVE".toByteArray())
            os.write("fmt ".toByteArray())
            os.write(intToByteArray(16))
            os.write(shortToByteArray(1))
            os.write(shortToByteArray(channels))
            os.write(intToByteArray(sampleRate))
            os.write(intToByteArray(byteRate))
            os.write(shortToByteArray(channels * bitDepth / 8))
            os.write(shortToByteArray(bitDepth))
            os.write("data".toByteArray())
            os.write(intToByteArray(dataSize))
            os.write(pcmData)
        }
    }

    private fun intToByteArray(value: Int): ByteArray {
        return byteArrayOf(
            (value and 0xff).toByte(),
            ((value shr 8) and 0xff).toByte(),
            ((value shr 16) and 0xff).toByte(),
            ((value shr 24) and 0xff).toByte()
        )
    }

    private fun shortToByteArray(value: Int): ByteArray {
        val shortVal = value.toShort()
        return byteArrayOf(
            (shortVal.toInt() and 0xff).toByte(),
            ((shortVal.toInt() shr 8) and 0xff).toByte()
        )
    }
}