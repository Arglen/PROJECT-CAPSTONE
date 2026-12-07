package com.example.system_mini_capstone.admin.users

import android.util.Log
import com.example.system_mini_capstone.BuildConfig
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

interface UserManagementRepository {
    suspend fun fetchUsers(): List<AdminUserAccount>
    suspend fun updateUserRole(userId: String, newRole: AccountRole): Result<Unit>
}

class UserManagementRepositoryImpl : UserManagementRepository {

    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val collection = firestore.collection("users")

    private fun wrapError(action: String, e: Exception): Nothing {
        val debugSuffix = if (BuildConfig.DEBUG) " (${e.javaClass.simpleName}: ${e.message})" else ""
        val msg = "Failed to $action$debugSuffix"
        Log.e("UserManagementRepo", msg, e)
        throw Exception(msg, e)
    }

    override suspend fun fetchUsers(): List<AdminUserAccount> = withContext(Dispatchers.IO) {
        try {
            val snapshot = withTimeout(8000) {
                collection.orderBy("createdAt", Query.Direction.DESCENDING).get().await()
            }
            snapshot.documents.mapNotNull { doc ->
                try {
                    val uid = doc.getString("uid") ?: doc.id
                    val email = doc.getString("email") ?: ""
                    var displayName = doc.getString("displayName") ?: ""
                    if (displayName.isBlank() && email.isNotBlank()) {
                        displayName = email.substringBefore("@")
                    }
                    if (displayName.isBlank()) displayName = "User"

                    val roleStr = doc.getString("role") ?: AccountRole.USER.name
                    val role = try {
                        AccountRole.valueOf(roleStr.uppercase())
                    } catch (_: Throwable) {
                        AccountRole.USER
                    }

                    val createdAt = doc.getLong("createdAt") ?: 0L
                    val formattedDate = if (createdAt > 0) {
                        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(createdAt))
                    } else {
                        "Joined recently"
                    }

                    AdminUserAccount(
                        userId = uid,
                        fullName = displayName,
                        email = email,
                        role = role,
                        createdAt = createdAt,
                        lastActiveFormatted = "Joined $formattedDate"
                    )
                } catch (e: Exception) {
                    Log.e("UserManagementRepo", "Error parsing user document ${doc.id}", e)
                    null
                }
            }
        } catch (e: Exception) {
            wrapError("fetch users", e)
        }
    }

    override suspend fun updateUserRole(userId: String, newRole: AccountRole): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            withTimeout(8000) {
                collection.document(userId).set(
                    mapOf("role" to newRole.name),
                    SetOptions.merge()
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("UserManagementRepo", "Failed to update user role", e)
            Result.failure(e)
        }
    }
}
