package com.example.system_mini_capstone.admin.analytics

data class ActivityLogEntry(
    val action: String,
    val adminEmail: String,
    val timeFormatted: String
)

data class RealAnalyticsOverview(
    val totalUsers: Long = 0,
    val adminsCount: Long = 0,
    val learnersCount: Long = 0,
    val publishedLessonsCount: Long = 0,
    val draftLessonsCount: Long = 0,
    val totalSignSamples: Long = 0,
    val distinctSignsCount: Int = 0,
    val recentLogs: List<ActivityLogEntry> = emptyList()
)
