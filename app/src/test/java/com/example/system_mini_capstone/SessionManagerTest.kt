package com.example.system_mini_capstone

import com.example.system_mini_capstone.data.SessionManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionManagerTest {

    @Test
    fun testEvaluateSessionValidity_Guest() {
        val valid = SessionManager.evaluateSessionValidity(
            role = "GUEST",
            token = null,
            isDebug = false,
            firebaseSignedIn = false,
            nowSeconds = 1000L
        )
        assertTrue(valid)
    }

    @Test
    fun testEvaluateSessionValidity_NoToken() {
        val valid = SessionManager.evaluateSessionValidity(
            role = "USER",
            token = null,
            isDebug = true,
            firebaseSignedIn = true,
            nowSeconds = 1000L
        )
        assertFalse(valid)
    }

    @Test
    fun testEvaluateSessionValidity_DevSignatureDebugValid() {
        val token = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjIwMDB9.dev_signature"
        val valid = SessionManager.evaluateSessionValidity(
            role = "USER",
            token = token,
            isDebug = true,
            firebaseSignedIn = false,
            nowSeconds = 1000L
        )
        assertTrue(valid)
    }

    @Test
    fun testEvaluateSessionValidity_DevSignatureReleaseInvalid() {
        val token = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjIwMDB9.dev_signature"
        val valid = SessionManager.evaluateSessionValidity(
            role = "USER",
            token = token,
            isDebug = false,
            firebaseSignedIn = false,
            nowSeconds = 1000L
        )
        assertFalse(valid)
    }

    @Test
    fun testEvaluateSessionValidity_FirebaseTokenSignedIn() {
        val token = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjEwMH0.signature"
        val valid = SessionManager.evaluateSessionValidity(
            role = "USER",
            token = token,
            isDebug = true,
            firebaseSignedIn = true,
            nowSeconds = 2000L
        )
        assertTrue(valid)
    }

    @Test
    fun testEvaluateSessionValidity_FirebaseTokenSignedOut() {
        val token = "fb_token_12345"
        val valid = SessionManager.evaluateSessionValidity(
            role = "USER",
            token = token,
            isDebug = true,
            firebaseSignedIn = false,
            nowSeconds = 1000L
        )
        assertFalse(valid)
    }
}
