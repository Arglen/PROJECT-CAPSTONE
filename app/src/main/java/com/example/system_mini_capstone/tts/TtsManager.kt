package com.example.system_mini_capstone.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/**
 * Encapsulates the Android TextToSpeech engine with initialization safety, debounced speech output,
 * and text sanitization (removing emoji, markdown, brackets, and URLs).
 */
class TtsManager(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.let { engine ->
                val result = engine.setLanguage(Locale.US)
                if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                    isInitialized = true
                    engine.setSpeechRate(0.95f)
                    Log.i(TAG, "TextToSpeech engine initialized successfully")
                } else {
                    Log.w(TAG, "Language US not supported or missing data")
                }
            }
        } else {
            Log.e(TAG, "TextToSpeech initialization failed with status $status")
        }
    }

    fun speak(text: String) {
        if (!isInitialized || text.isBlank()) return
        tts?.stop() // Stop any speech in progress (no overlapping audio)
        val clean = sanitizeForSpeech(text)
        if (clean.isNotBlank()) {
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, clean.hashCode().toString())
        } else {
            Log.w(TAG, "Text was empty after sanitization")
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }

    companion object {
        private const val TAG = "TtsManager"

        /**
         * Sanitizes text for Text-to-Speech: removes emoji, markdown symbols, bracketed labels,
         * quotes, URLs, and arrows while keeping normal sentence punctuation (. , ! ?).
         */
        fun sanitizeForSpeech(raw: String): String {
            if (raw.isBlank()) return ""
            var text = raw

            // 1. Remove URLs
            text = text.replace(Regex("https?://\\S+|www\\.\\S+"), "")

            // 2. Remove brackets and their contents if bracketed labels
            text = text.replace(Regex("\\[[^]]*\\]"), "")
            text = text.replace(Regex("\\([^)]*\\)"), "")
            text = text.replace(Regex("\\{[^}]*\\}"), "")

            // 3. Remove markdown and special symbols
            text = text.replace(Regex("[*#_`~>|→←]"), "")

            // 4. Remove quotes
            text = text.replace(Regex("[\"'\u201C\u201D\u2018\u2019]"), "")

            // 5. Remove emoji and pictographs
            text = text.replace(Regex("[\\p{So}\\p{Cn}]|[\\x{1F300}-\\x{1FAFF}]|[\\x{2600}-\\x{27BF}]"), "")

            // 6. Collapse repeated punctuation
            text = text.replace(Regex("!+"), "!")
            text = text.replace(Regex("\\?+"), "?")
            text = text.replace(Regex("\\.+"), ".")

            // 7. Clean up spaces before punctuation and collapse multiple spaces
            text = text.replace(Regex("\\s+([.,!?])"), "$1")
            text = text.replace(Regex("\\s+"), " ").trim()

            return text
        }
    }
}
