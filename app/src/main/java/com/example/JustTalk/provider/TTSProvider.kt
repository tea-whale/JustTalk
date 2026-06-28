package com.example.JustTalk.provider

import java.io.File

interface TTSProvider {
    suspend fun synthesize(text: String): File
}
