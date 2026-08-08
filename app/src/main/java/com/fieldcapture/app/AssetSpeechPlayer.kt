package com.fieldcapture.app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper

class AssetSpeechPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val loadedSoundIds = mutableSetOf<Int>()
    private val soundIds = mutableMapOf<String, Int>()
    private val durationsMs = mutableMapOf<String, Long>()
    private var generation = 0
    private var currentStreamId = 0

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        .build()

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) loadedSoundIds += sampleId
        }
        allTokens.forEach(::loadToken)
    }

    fun speak(text: String): Boolean {
        val tokens = tokensFor(text)
        if (tokens.isEmpty()) return false
        if (Looper.myLooper() == Looper.getMainLooper()) {
            start(tokens)
        } else {
            mainHandler.post { start(tokens) }
        }
        return true
    }

    fun release() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            stopOnMain()
            soundPool.release()
        } else {
            mainHandler.post {
                stopOnMain()
                soundPool.release()
            }
        }
    }

    private fun loadToken(token: String) {
        try {
            durationsMs[token] = readWavDurationMs(token)
            appContext.assets.openFd("tts/$token.wav").use { descriptor ->
                val soundId = soundPool.load(descriptor, 1)
                if (soundId != 0) soundIds[token] = soundId
            }
        } catch (_: Throwable) {
        }
    }

    private fun start(tokens: List<String>) {
        stopOnMain()
        generation += 1
        playAt(tokens, index = 0, playGeneration = generation, retryCount = 0)
    }

    private fun stopOnMain() {
        generation += 1
        mainHandler.removeCallbacksAndMessages(null)
        if (currentStreamId != 0) {
            soundPool.stop(currentStreamId)
            currentStreamId = 0
        }
    }

    private fun playAt(tokens: List<String>, index: Int, playGeneration: Int, retryCount: Int) {
        if (playGeneration != generation || index >= tokens.size) return
        val token = tokens[index]
        val soundId = soundIds[token]
        if (soundId == null) {
            playAt(tokens, index + 1, playGeneration, retryCount = 0)
            return
        }
        if (soundId !in loadedSoundIds) {
            if (retryCount < MAX_LOAD_RETRY) {
                mainHandler.postDelayed(
                    { playAt(tokens, index, playGeneration, retryCount + 1) },
                    LOAD_RETRY_DELAY_MS
                )
            } else {
                playAt(tokens, index + 1, playGeneration, retryCount = 0)
            }
            return
        }

        currentStreamId = soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
        val delayMs = if (currentStreamId == 0) {
            SHORT_SKIP_DELAY_MS
        } else {
            (durationsMs[token] ?: DEFAULT_TOKEN_DURATION_MS) + TOKEN_GAP_MS
        }
        mainHandler.postDelayed(
            { playAt(tokens, index + 1, playGeneration, retryCount = 0) },
            delayMs
        )
    }

    private fun readWavDurationMs(token: String): Long {
        return try {
            appContext.assets.open("tts/$token.wav").use { stream ->
                val header = ByteArray(WAV_HEADER_BYTES)
                if (stream.read(header) < WAV_HEADER_BYTES) return DEFAULT_TOKEN_DURATION_MS
                val byteRate = littleEndianInt(header, BYTE_RATE_OFFSET)
                val dataSize = littleEndianInt(header, DATA_SIZE_OFFSET)
                if (byteRate <= 0 || dataSize <= 0) {
                    DEFAULT_TOKEN_DURATION_MS
                } else {
                    ((dataSize.toLong() * 1000L) / byteRate).coerceIn(220L, 1800L)
                }
            }
        } catch (_: Throwable) {
            DEFAULT_TOKEN_DURATION_MS
        }
    }

    private fun littleEndianInt(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun tokensFor(text: String): List<String> {
        val source = text.trim()
        if (source.contains("已完成全部小区")) return listOf("complete")
        if (source.contains("暂停")) return listOf("paused")

        val tokens = mutableListOf<String>()
        var body = source
        if (body.contains("下一个")) {
            tokens += "prefix_next"
            body = body.replace("下一个", "")
        }

        var unknownAdded = false
        body.forEach { char ->
            val token = when {
                char in '0'..'9' -> "digit_$char"
                char in 'A'..'Z' || char in 'a'..'z' -> "letter_${char.lowercaseChar()}"
                char in ignoredCharacters || char.isWhitespace() -> null
                else -> chineseCharacterTokens[char] ?: if (!unknownAdded) {
                    unknownAdded = true
                    "look_screen"
                } else {
                    null
                }
            }
            if (token != null) tokens += token
        }
        return tokens.ifEmpty { listOf("look_screen") }
    }

    companion object {
        private const val MAX_LOAD_RETRY = 20
        private const val LOAD_RETRY_DELAY_MS = 50L
        private const val TOKEN_GAP_MS = 45L
        private const val SHORT_SKIP_DELAY_MS = 90L
        private const val DEFAULT_TOKEN_DURATION_MS = 520L
        private const val WAV_HEADER_BYTES = 44
        private const val BYTE_RATE_OFFSET = 28
        private const val DATA_SIZE_OFFSET = 40

        private val ignoredCharacters = setOf(
            ':', '：', ',', '，', '.', '。', '(', ')', '（', '）',
            '[', ']', '【', '】', '-', '_', '/', '\\'
        )

        private val chineseCharacterTokens = mapOf(
            '宁' to "han_ning",
            '缺' to "han_que",
            '失' to "han_shi",
            '小' to "han_xiao",
            '区' to "han_qu",
            '号' to "han_hao",
            '第' to "han_di",
            '行' to "han_hang",
            '列' to "han_lie"
        )

        private val allTokens =
            listOf("prefix_next", "complete", "paused", "look_screen") +
                ('0'..'9').map { "digit_$it" } +
                ('a'..'z').map { "letter_$it" } +
                chineseCharacterTokens.values.distinct()
    }
}
