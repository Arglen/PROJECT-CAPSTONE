package com.example.system_mini_capstone.admin.users

enum class AccountRole(val label: String) {
    ADMIN("Administrator"),
    USER("Learner")
}

/**
 * Administrative user profile with real Firestore accounts data.
 */
data class AdminUserAccount(
    val userId: String,
    val fullName: String,
    val email: String,
    val role: AccountRole,
    val createdAt: Long = 0L,
    val lastActiveFormatted: String = "Just now"
)
