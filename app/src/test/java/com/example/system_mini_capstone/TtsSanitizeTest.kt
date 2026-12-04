package com.example.system_mini_capstone

import com.example.system_mini_capstone.tts.TtsManager
import org.junit.Assert.assertEquals
import org.junit.Test

class TtsSanitizeTest {

    @Test
    fun testSanitizeForSpeech_EmojisAndMarkdown() {
        val raw = "Hello! 👋 *Nice* to meet _you_ ASL [Media Demonstration] check https://api.signlink.app done."
        val sanitized = TtsManager.sanitizeForSpeech(raw)
        assertEquals("Hello! Nice to meet you ASL check done.", sanitized)
    }

    @Test
    fun testSanitizeForSpeech_QuotesAndBrackets() {
        val raw = "Please say hello (note: optional)."
        val sanitized = TtsManager.sanitizeForSpeech(raw)
        assertEquals("Please say hello.", sanitized)
    }

    @Test
    fun testSanitizeForSpeech_RepeatedPunctuation() {
        val raw = "Really? Yes. Wow!"
        val sanitized = TtsManager.sanitizeForSpeech(raw)
        assertEquals("Really? Yes. Wow!", sanitized)
    }

    @Test
    fun testSanitizeForSpeech_NormalSentence() {
        val raw = "Welcome to SignLink, your sign language assistant."
        val sanitized = TtsManager.sanitizeForSpeech(raw)
        assertEquals("Welcome to SignLink, your sign language assistant.", sanitized)
    }
}
