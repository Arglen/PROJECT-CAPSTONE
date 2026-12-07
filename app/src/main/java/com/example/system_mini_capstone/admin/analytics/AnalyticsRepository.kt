package com.example.system_mini_capstone.admin.analytics

import android.util.Log
import com.example.system_mini_capstone.BuildConfig
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

interface AnalyticsRepository {
    suspend fun fetchOverview(): RealAnalyticsOverview
}

class AnalyticsRepositoryImpl : AnalyticsRepository {

    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private fun wrapError(action: String, e: Exception): Nothing {
        val debugSuffix = if (BuildConfig.DEBUG) " (${e.javaClass.simpleName}: ${e.message})" else ""
        val msg = "Failed to $action$debugSuffix"
        Log.e("AnalyticsRepository", msg, e)
        throw Exception(msg, e)
    }

    override suspend fun fetchOverview(): RealAnalyticsOverview = withContext(Dispatchers.IO) {
        try {
            val db = firestore

            val totalUsers = withTimeout(8000) {
                db.collection("users").count().get(AggregateSource.SERVER).await().count
            }
            val adminsCount = withTimeout(8000) {
                db.collection("users").whereEqualTo("role", "ADMIN").count().get(AggregateSource.SERVER).await().count
            }
            val learnersCount = withTimeout(8000) {
                db.collection("users").whereEqualTo("role", "USER").count().get(AggregateSource.SERVER).await().count
            }
            val publishedLessons = withTimeout(8000) {
                db.collection("lcms_lessons").whereEqualTo("status", "PUBLISHED").count().get(AggregateSource.SERVER).await().count
            }
            val draftLessons = withTimeout(8000) {
                db.collection("lcms_lessons").whereEqualTo("status", "DRAFT").count().get(AggregateSource.SERVER).await().count
            }
            val totalSamples = withTimeout(8000) {
                db.collection("signSamples").count().get(AggregateSource.SERVER).await().count
            }

            val distinctSigns = try {
                val samplesSnap = withTimeout(8000) {
                    db.collection("signSamples").get().await()
                }
                samplesSnap.documents.mapNotNull { it.getString("label") }.toSet().size
            } catch (_: Exception) {
                0
            }

            val logsSnap = try {
                withTimeout(8000) {
                    db.collection("admin_activity_logs")
                        .orderBy("timestamp", Query.Direction.DESCENDING)
                        .limit(10)
                        .get()
                        .await()
                }
            } catch (_: Exception) {
                null
            }

            val recentLogs = logsSnap?.documents?.mapNotNull { doc ->
                try {
                    val action = doc.getString("actionType") ?: doc.getString("action") ?: "ADMIN_ACTION"
                    val email = doc.getString("adminEmail") ?: "admin@signlink.app"
                    val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    val timeFormatted = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
                    ActivityLogEntry(action, email, timeFormatted)
                } catch (_: Exception) {
                    null
                }
            } ?: emptyList()

            RealAnalyticsOverview(
                totalUsers = totalUsers,
                adminsCount = adminsCount,
                learnersCount = learnersCount,
                publishedLessonsCount = publishedLessons,
                draftLessonsCount = draftLessons,
                totalSignSamples = totalSamples,
                distinctSignsCount = distinctSigns,
                recentLogs = recentLogs
            )
        } catch (e: Exception) {
            wrapError("fetch analytics overview", e)
        }
    }
}
