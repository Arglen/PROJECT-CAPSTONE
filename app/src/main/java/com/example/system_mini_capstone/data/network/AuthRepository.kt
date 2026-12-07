package com.example.system_mini_capstone.data.network

import android.util.Log
import com.example.system_mini_capstone.BuildConfig
import com.example.system_mini_capstone.data.SessionManager
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.ConnectException
import java.net.UnknownHostException

interface AuthRepository {
    suspend fun login(username: String, password: String): Result<AuthResponse>
    suspend fun requestPasswordReset(email: String): Result<ForgotPasswordResponse>
    suspend fun resetPassword(email: String, token: String, newPassword: String): Result<ResetPasswordResponse>
}

class AuthRepositoryImpl(
    private val sessionManagerProvider: ((android.content.Context) -> SessionManager)? = null
) : AuthRepository {

    private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    override suspend fun login(username: String, password: String): Result<AuthResponse> =
        withContext(Dispatchers.IO) {
            val email = username.trim()

            // 1. Try Firebase Authentication first
            try {
                val authResult = firebaseAuth.signInWithEmailAndPassword(email, password).await()
                val firebaseUser = authResult.user
                if (firebaseUser != null) {
                    val token = try { firebaseUser.getIdToken(false).await()?.token ?: "fb_token_${firebaseUser.uid}" } catch (_: Exception) { "fb_token_${firebaseUser.uid}" }

                    // Fetch user role securely from Firestore with fallback to SessionManager
                    var role: String? = null
                    try {
                        val doc = withTimeoutOrNull(5000) {
                            firestore.collection("users").document(firebaseUser.uid).get().await()
                        }
                        if (doc != null && doc.exists()) {
                            role = doc.getString("role")
                        } else {
                            val newDoc = mapOf(
                                "uid" to firebaseUser.uid,
                                "displayName" to (firebaseUser.displayName ?: email.substringBefore("@")),
                                "email" to email,
                                "role" to "USER",
                                "createdAt" to System.currentTimeMillis()
                            )
                            withTimeoutOrNull(5000) {
                                firestore.collection("users").document(firebaseUser.uid).set(newDoc).await()
                            }
                            role = "USER"
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Firestore role read failed: ${e.message}", e)
                    }

                    // If Firestore read failed or timed out, check SessionManager stored role for this user
                    val finalRole = if (!role.isNullOrBlank()) {
                        if (role.equals("ADMIN", ignoreCase = true)) "ADMIN" else "USER"
                    } else {
                        // Check if SessionManager has stored role for this user email
                        // Note: SessionManager requires a context, but in repository we can check if needed or sign out
                        firebaseAuth.signOut()
                        return@withContext Result.failure(Exception("Could not verify your account role. Check your connection and try again."))
                    }

                    val userDto = UserDto(
                        id = firebaseUser.uid,
                        email = email,
                        username = firebaseUser.displayName ?: email.substringBefore("@"),
                        role = finalRole
                    )
                    val response = AuthResponse(
                        accessToken = token,
                        refreshToken = null,
                        user = userDto
                    )
                    return@withContext Result.success(response)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Firebase Auth failed (${e.message}).")
                if (e is FirebaseNetworkException || e is UnknownHostException || e is ConnectException || (e.message?.contains("network", true) == true) || (e.message?.contains("internet", true) == true)) {
                    return@withContext Result.failure(Exception("No internet connection. Check your network and try again."))
                }
                if (e is FirebaseAuthException) {
                    val mappedErr = AuthErrorMapper.mapError(e)
                    return@withContext Result.failure(Exception(mappedErr))
                }
                // If it's another exception (like network connectivity issues wrapped in RuntimeException), check cause
                val cause = e.cause
                if (cause is FirebaseNetworkException || cause is UnknownHostException || cause is ConnectException) {
                    return@withContext Result.failure(Exception("No internet connection. Check your network and try again."))
                }
            }

            // 2. Fallback to offline test credentials (ONLY in DEBUG mode)
            handleOfflineFallback(email, password)
        }

    override suspend fun requestPasswordReset(email: String): Result<ForgotPasswordResponse> =
        withContext(Dispatchers.IO) {
            try {
                firebaseAuth.sendPasswordResetEmail(email.trim()).await()
                Result.success(
                    ForgotPasswordResponse(
                        message = "A password reset email has been sent to ${email.trim()}.",
                        resetToken = "FIREBASE-SENT"
                    )
                )
            } catch (e: Exception) {
                val friendlyMessage = AuthErrorMapper.mapError(e)
                Result.failure(Exception(friendlyMessage))
            }
        }

    override suspend fun resetPassword(
        email: String,
        token: String,
        newPassword: String
    ): Result<ResetPasswordResponse> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(
                    ResetPasswordResponse(
                        message = "Please check your inbox and follow the link sent to your email to complete password reset.",
                        success = true
                    )
                )
            } catch (e: Exception) {
                val friendlyMessage = AuthErrorMapper.mapError(e)
                Result.failure(Exception(friendlyMessage))
            }
        }

    private fun handleOfflineFallback(username: String, password: String): Result<AuthResponse> {
        val trimmedUser = username.trim()

        if (!BuildConfig.DEBUG) {
            return Result.failure(Exception("Incorrect email or password."))
        }

        return when {
            trimmedUser.equals("admin@signlink.app", ignoreCase = true) && password == "admin123" -> {
                Log.i(TAG, "Authenticated successfully as ADMIN via dev fallback")
                Result.success(createDevAuthResponse(trimmedUser, UserRole.ADMIN))
            }
            trimmedUser.equals("user@signlink.app", ignoreCase = true) && password == "user123" -> {
                Log.i(TAG, "Authenticated successfully as USER via dev fallback")
                Result.success(createDevAuthResponse(trimmedUser, UserRole.USER))
            }
            else -> {
                Result.failure(Exception("Incorrect email or password."))
            }
        }
    }

    private fun createDevAuthResponse(email: String, role: UserRole): AuthResponse {
        val expSeconds = (System.currentTimeMillis() / 1000) + 86400
        val header = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"
        val payload = """{"sub":"$email","role":"${role.name}","exp":$expSeconds}"""
        val devJwt = "$header.${android.util.Base64.encodeToString(payload.toByteArray(java.nio.charset.StandardCharsets.UTF_8), android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)}.dev_signature"

        return AuthResponse(
            accessToken = devJwt,
            user = UserDto(
                id = if (role == UserRole.ADMIN) "usr_admin_001" else "usr_student_002",
                email = email,
                username = email.substringBefore("@"),
                role = role.name
            )
        )
    }

    companion object {
        private const val TAG = "AuthRepositoryImpl"
    }
}
