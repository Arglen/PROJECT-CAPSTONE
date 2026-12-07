package com.example.system_mini_capstone.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.system_mini_capstone.BuildConfig
import com.example.system_mini_capstone.data.network.AuthResponse
import com.google.firebase.auth.FirebaseAuth
import java.nio.charset.StandardCharsets

/**
 * Manages secure user session storage and token validation using EncryptedSharedPreferences.
 */
@Suppress("DEPRECATION")
class SessionManager(context: Context) {

    private val sharedPreferences: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (t: Throwable) {
        Log.e(TAG, "Failed to initialize EncryptedSharedPreferences, clearing and falling back to private prefs", t)
        try {
            context.deleteSharedPreferences(PREFS_FILE_NAME)
        } catch (_: Throwable) {}
        context.getSharedPreferences(FALLBACK_PREFS_FILE_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Persists the complete authentication session returned from OAuth2 / JWT backend.
     */
    fun saveAuthSession(response: AuthResponse) {
        sharedPreferences.edit().apply {
            putString(KEY_AUTH_TOKEN, response.accessToken)
            putString(KEY_REFRESH_TOKEN, response.refreshToken)
            response.user?.let { user ->
                putString(KEY_USER_ROLE, if (user.role.equals("ADMIN", ignoreCase = true)) "ADMIN" else "USER")
                putString(KEY_USER_EMAIL, user.email)
                putString(KEY_USERNAME, user.username)
            }
            apply()
        }
    }

    /**
     * Persists a direct user session (e.g. from Firebase Auth).
     */
    fun saveUserSession(uid: String, email: String, displayName: String, role: String) {
        sharedPreferences.edit().apply {
            putString(KEY_AUTH_TOKEN, "fb_token_$uid")
            remove(KEY_REFRESH_TOKEN)
            putString(KEY_USER_ROLE, if (role.equals("ADMIN", ignoreCase = true)) "ADMIN" else "USER")
            putString(KEY_USER_EMAIL, email)
            putString(KEY_USERNAME, displayName)
            apply()
        }
    }

    /**
     * Persists a local Guest mode session with no auth token.
     */
    fun saveGuestSession() {
        sharedPreferences.edit().apply {
            remove(KEY_AUTH_TOKEN)
            remove(KEY_REFRESH_TOKEN)
            putString(KEY_USER_ROLE, "GUEST")
            putString(KEY_USER_EMAIL, "guest@signlink.app")
            putString(KEY_USERNAME, "Guest")
            apply()
        }
    }

    /**
     * Updates the stored user role safely.
     */
    fun saveUserRole(role: String) {
        val safeRole = if (role.equals("ADMIN", ignoreCase = true)) "ADMIN" else if (role.equals("GUEST", ignoreCase = true)) "GUEST" else "USER"
        sharedPreferences.edit().putString(KEY_USER_ROLE, safeRole).apply()
    }

    /**
     * Persists the authentication token directly.
     */
    fun saveAuthToken(token: String) {
        sharedPreferences.edit()
            .putString(KEY_AUTH_TOKEN, token)
            .apply()
    }

    /**
     * Retrieves the stored authentication token.
     */
    fun getAuthToken(): String? {
        return sharedPreferences.getString(KEY_AUTH_TOKEN, null)
    }

    /**
     * Retrieves the stored refresh token.
     */
    fun getRefreshToken(): String? {
        return sharedPreferences.getString(KEY_REFRESH_TOKEN, null)
    }

    /**
     * Retrieves the role assigned to the authenticated user ("USER", "ADMIN", or "GUEST").
     */
    fun getUserRole(): String {
        val role = sharedPreferences.getString(KEY_USER_ROLE, "USER") ?: "USER"
        return if (role.equals("ADMIN", ignoreCase = true)) "ADMIN" else if (role.equals("GUEST", ignoreCase = true)) "GUEST" else "USER"
    }

    /**
     * Retrieves the email of the authenticated user.
     */
    fun getUserEmail(): String? {
        return sharedPreferences.getString(KEY_USER_EMAIL, null)
    }

    /**
     * Retrieves the username of the authenticated user.
     */
    fun getUsername(): String? {
        return sharedPreferences.getString(KEY_USERNAME, null)
    }

    /**
     * Checks if a valid authentication token or Guest session exists and has not expired.
     */
    fun isSessionValid(): Boolean {
        val role = getUserRole()
        val token = getAuthToken()
        val isDebug = BuildConfig.DEBUG
        val firebaseSignedIn = try {
            FirebaseAuth.getInstance().currentUser != null
        } catch (e: Exception) {
            try { Log.e(TAG, "Error checking FirebaseAuth current user", e) } catch (_: Throwable) {}
            false
        }
        val nowSeconds = System.currentTimeMillis() / 1000

        val valid = evaluateSessionValidity(role, token, isDebug, firebaseSignedIn, nowSeconds)
        if (!valid && role != "GUEST") {
            clearSession()
        }
        return valid
    }

    /**
     * Clears all session data (logout / expired token).
     */
    fun clearSession() {
        sharedPreferences.edit()
            .remove(KEY_AUTH_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_ROLE)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USERNAME)
            .apply()
    }

    companion object {
        private const val TAG = "SessionManager"
        private const val PREFS_FILE_NAME = "secure_user_session_prefs"
        private const val FALLBACK_PREFS_FILE_NAME = "user_session_fallback_prefs"
        private const val KEY_AUTH_TOKEN = "key_auth_token"
        private const val KEY_REFRESH_TOKEN = "key_refresh_token"
        private const val KEY_USER_ROLE = "key_user_role"
        private const val KEY_USER_EMAIL = "key_user_email"
        private const val KEY_USERNAME = "key_username"

        /**
         * Pure evaluation function for session validity rules a to d.
         */
        fun evaluateSessionValidity(
            role: String,
            token: String?,
            isDebug: Boolean,
            firebaseSignedIn: Boolean,
            nowSeconds: Long
        ): Boolean {
            // a. Role GUEST: valid.
            if (role == "GUEST") return true

            // b. No stored token: invalid.
            if (token.isNullOrBlank()) return false

            // c. Token ends with ".dev_signature": only valid when BuildConfig.DEBUG is true AND its "exp" claim has not passed.
            if (token.endsWith(".dev_signature")) {
                if (!isDebug) return false
                return !isJwtExpiredAtStatic(token, nowSeconds)
            }

            // d. Any other token (Firebase ID token or "fb_token_<uid>"): valid if and only if firebaseSignedIn == true.
            return firebaseSignedIn
        }

        @SuppressLint("NewApi")
        private fun isJwtExpiredAtStatic(jwtToken: String, currentTimeSeconds: Long): Boolean {
            return try {
                val parts = jwtToken.split(".")
                if (parts.size < 2) return true

                val payloadEncoded = parts[1]
                val decodedBytes = try {
                    android.util.Base64.decode(payloadEncoded, android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP)
                } catch (_: Throwable) {
                    val padded = payloadEncoded.padEnd((payloadEncoded.length + 3) / 4 * 4, '=')
                    java.util.Base64.getUrlDecoder().decode(padded)
                }
                val payloadJson = String(decodedBytes, StandardCharsets.UTF_8)

                val expMatch = Regex("\"exp\"\\s*:\\s*(\\d+)").find(payloadJson)
                if (expMatch != null) {
                    val expSeconds = expMatch.groupValues[1].toLong()
                    currentTimeSeconds >= expSeconds
                } else {
                    false
                }
            } catch (e: Exception) {
                try {
                    Log.e(TAG, "Error decoding or parsing JWT payload", e)
                } catch (_: Throwable) {}
                true
            }
        }
    }
}
