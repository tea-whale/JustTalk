package com.example.JustTalk.provider

import java.io.File

interface STTProvider {
    suspend fun recognize(audioFile: File): String
}
