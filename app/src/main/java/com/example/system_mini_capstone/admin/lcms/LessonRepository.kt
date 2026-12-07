package com.example.system_mini_capstone.admin.lcms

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
import java.util.UUID

interface LessonRepository {
    suspend fun fetchLessons(): List<LessonItem>
    suspend fun fetchPublishedLessons(): List<LessonItem>
    suspend fun getLessonById(lessonId: String): LessonItem?
    suspend fun saveLesson(lesson: LessonItem): LessonItem
    suspend fun deleteLesson(lessonId: String): Boolean
}

class LessonRepositoryImpl : LessonRepository {

    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val collection = firestore.collection("lcms_lessons")

    private fun wrapError(action: String, e: Exception): Nothing {
        val debugSuffix = if (BuildConfig.DEBUG) " (${e.javaClass.simpleName}: ${e.message})" else ""
        val msg = "Failed to $action$debugSuffix"
        Log.e("LessonRepository", msg, e)
        throw Exception(msg, e)
    }

    override suspend fun fetchLessons(): List<LessonItem> = withContext(Dispatchers.IO) {
        try {
            val snapshot = withTimeout(8000) {
                collection.orderBy("updatedAt", Query.Direction.DESCENDING).get().await()
            }
            snapshot.documents.mapNotNull { doc ->
                try {
                    val id = doc.getString("lessonId") ?: doc.id
                    val title = doc.getString("title") ?: ""
                    val category = doc.getString("category") ?: ""
                    val difficultyStr = doc.getString("difficulty") ?: LessonDifficulty.BEGINNER.name
                    val difficulty = try { LessonDifficulty.valueOf(difficultyStr) } catch (_: Throwable) { LessonDifficulty.BEGINNER }
                    val description = doc.getString("description") ?: ""
                    @Suppress("UNCHECKED_CAST")
                    val instructionSteps = doc.get("instructionSteps") as? List<String> ?: emptyList()
                    val targetLandmarksDescription = doc.getString("targetLandmarksDescription") ?: ""
                    val mediaTypeStr = doc.getString("mediaType") ?: LessonMediaType.VIDEO_LOOP.name
                    val mediaType = try { LessonMediaType.valueOf(mediaTypeStr) } catch (_: Throwable) { LessonMediaType.VIDEO_LOOP }
                    val mediaUrl = doc.getString("mediaUrl") ?: ""
                    val ttsPronunciation = doc.getString("ttsPronunciation") ?: ""
                    val statusStr = doc.getString("status") ?: LessonStatus.DRAFT.name
                    val status = try { LessonStatus.valueOf(statusStr) } catch (_: Throwable) { LessonStatus.DRAFT }
                    val updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                    val formattedDate = if (updatedAt > 0) {
                        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(updatedAt))
                    } else {
                        "Just now"
                    }
                    val estimatedMinutes = doc.getLong("estimatedMinutes")?.toInt() ?: 3

                    LessonItem(
                        lessonId = id,
                        title = title,
                        category = category,
                        difficulty = difficulty,
                        description = description,
                        instructionSteps = instructionSteps,
                        targetLandmarksDescription = targetLandmarksDescription,
                        mediaType = mediaType,
                        mediaUrl = mediaUrl,
                        ttsPronunciation = ttsPronunciation,
                        status = status,
                        lastUpdatedFormatted = formattedDate,
                        estimatedMinutes = estimatedMinutes
                    )
                } catch (e: Exception) {
                    Log.e("LessonRepository", "Error parsing lesson document ${doc.id}", e)
                    null
                }
            }
        } catch (e: Exception) {
            wrapError("fetch lessons", e)
        }
    }

    override suspend fun fetchPublishedLessons(): List<LessonItem> = withContext(Dispatchers.IO) {
        try {
            val snapshot = withTimeout(8000) {
                collection.whereEqualTo("status", LessonStatus.PUBLISHED.name).get().await()
            }
            val sortedDocs = snapshot.documents.sortedByDescending { it.getLong("updatedAt") ?: 0L }
            sortedDocs.mapNotNull { doc ->
                try {
                    val id = doc.getString("lessonId") ?: doc.id
                    val title = doc.getString("title") ?: ""
                    val category = doc.getString("category") ?: ""
                    val difficultyStr = doc.getString("difficulty") ?: LessonDifficulty.BEGINNER.name
                    val difficulty = try { LessonDifficulty.valueOf(difficultyStr) } catch (_: Throwable) { LessonDifficulty.BEGINNER }
                    val description = doc.getString("description") ?: ""
                    @Suppress("UNCHECKED_CAST")
                    val instructionSteps = doc.get("instructionSteps") as? List<String> ?: emptyList()
                    val targetLandmarksDescription = doc.getString("targetLandmarksDescription") ?: ""
                    val mediaTypeStr = doc.getString("mediaType") ?: LessonMediaType.VIDEO_LOOP.name
                    val mediaType = try { LessonMediaType.valueOf(mediaTypeStr) } catch (_: Throwable) { LessonMediaType.VIDEO_LOOP }
                    val mediaUrl = doc.getString("mediaUrl") ?: ""
                    val ttsPronunciation = doc.getString("ttsPronunciation") ?: ""
                    val statusStr = doc.getString("status") ?: LessonStatus.PUBLISHED.name
                    val status = try { LessonStatus.valueOf(statusStr) } catch (_: Throwable) { LessonStatus.PUBLISHED }
                    val updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                    val formattedDate = if (updatedAt > 0) {
                        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(updatedAt))
                    } else {
                        "Just now"
                    }
                    val estimatedMinutes = doc.getLong("estimatedMinutes")?.toInt() ?: 3

                    LessonItem(
                        lessonId = id,
                        title = title,
                        category = category,
                        difficulty = difficulty,
                        description = description,
                        instructionSteps = instructionSteps,
                        targetLandmarksDescription = targetLandmarksDescription,
                        mediaType = mediaType,
                        mediaUrl = mediaUrl,
                        ttsPronunciation = ttsPronunciation,
                        status = status,
                        lastUpdatedFormatted = formattedDate,
                        estimatedMinutes = estimatedMinutes
                    )
                } catch (e: Exception) {
                    Log.e("LessonRepository", "Error parsing published lesson ${doc.id}", e)
                    null
                }
            }
        } catch (e: Exception) {
            wrapError("fetch published lessons", e)
        }
    }

    override suspend fun getLessonById(lessonId: String): LessonItem? = withContext(Dispatchers.IO) {
        try {
            val doc = withTimeout(8000) {
                collection.document(lessonId).get().await()
            }
            if (!doc.exists()) return@withContext null
            val id = doc.getString("lessonId") ?: doc.id
            val title = doc.getString("title") ?: ""
            val category = doc.getString("category") ?: ""
            val difficultyStr = doc.getString("difficulty") ?: LessonDifficulty.BEGINNER.name
            val difficulty = try { LessonDifficulty.valueOf(difficultyStr) } catch (_: Throwable) { LessonDifficulty.BEGINNER }
            val description = doc.getString("description") ?: ""
            @Suppress("UNCHECKED_CAST")
            val instructionSteps = doc.get("instructionSteps") as? List<String> ?: emptyList()
            val targetLandmarksDescription = doc.getString("targetLandmarksDescription") ?: ""
            val mediaTypeStr = doc.getString("mediaType") ?: LessonMediaType.VIDEO_LOOP.name
            val mediaType = try { LessonMediaType.valueOf(mediaTypeStr) } catch (_: Throwable) { LessonMediaType.VIDEO_LOOP }
            val mediaUrl = doc.getString("mediaUrl") ?: ""
            val ttsPronunciation = doc.getString("ttsPronunciation") ?: ""
            val statusStr = doc.getString("status") ?: LessonStatus.DRAFT.name
            val status = try { LessonStatus.valueOf(statusStr) } catch (_: Throwable) { LessonStatus.DRAFT }
            val updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
            val formattedDate = if (updatedAt > 0) {
                SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(updatedAt))
            } else {
                "Just now"
            }
            val estimatedMinutes = doc.getLong("estimatedMinutes")?.toInt() ?: 3

            LessonItem(
                lessonId = id,
                title = title,
                category = category,
                difficulty = difficulty,
                description = description,
                instructionSteps = instructionSteps,
                targetLandmarksDescription = targetLandmarksDescription,
                mediaType = mediaType,
                mediaUrl = mediaUrl,
                ttsPronunciation = ttsPronunciation,
                status = status,
                lastUpdatedFormatted = formattedDate,
                estimatedMinutes = estimatedMinutes
            )
        } catch (e: Exception) {
            wrapError("get lesson by id", e)
        }
    }

    override suspend fun saveLesson(lesson: LessonItem): LessonItem = withContext(Dispatchers.IO) {
        try {
            val id = if (lesson.lessonId.isBlank() || !lesson.lessonId.startsWith("LSN-")) {
                "LSN-" + UUID.randomUUID().toString().substring(0, 8).uppercase()
            } else {
                lesson.lessonId
            }
            val now = System.currentTimeMillis()
            val formattedDate = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(now))

            val map = mutableMapOf<String, Any?>()
            map["lessonId"] = id
            map["title"] = lesson.title
            map["category"] = lesson.category
            map["difficulty"] = lesson.difficulty.name
            map["description"] = lesson.description
            map["instructionSteps"] = lesson.instructionSteps
            map["targetLandmarksDescription"] = lesson.targetLandmarksDescription
            map["mediaType"] = lesson.mediaType.name
            map["mediaUrl"] = lesson.mediaUrl
            map["ttsPronunciation"] = lesson.ttsPronunciation
            map["status"] = lesson.status.name
            map["updatedAt"] = now
            map["estimatedMinutes"] = lesson.estimatedMinutes

            withTimeout(8000) {
                collection.document(id).set(map, SetOptions.merge()).await()
            }

            lesson.copy(
                lessonId = id,
                lastUpdatedFormatted = formattedDate
            )
        } catch (e: Exception) {
            wrapError("save lesson", e)
        }
    }

    override suspend fun deleteLesson(lessonId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            withTimeout(8000) {
                collection.document(lessonId).delete().await()
            }
            true
        } catch (e: Exception) {
            wrapError("delete lesson", e)
        }
    }
}
