package com.example.system_mini_capstone.admin.maintenance

import android.content.Context
import com.example.system_mini_capstone.BuildConfig
import com.example.system_mini_capstone.admin.studio.SignSampleLocalStore
import com.example.system_mini_capstone.ml.SignMatcherEngine
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

data class SystemStatusInfo(
    val dbStatus: String = "OK",
    val dbLatencyMs: Long = 0L,
    val authUserEmail: String = "Not signed in",
    val appVersion: String = "1.0",
    val localSamplesCount: Int = 0,
    val cloudSamplesCount: Long = 0L
)

interface MaintenanceRepository {
    suspend fun fetchSystemStatus(context: Context): SystemStatusInfo
    suspend fun resyncSignSamples(context: Context): Int
}

class MaintenanceRepositoryImpl : MaintenanceRepository {

    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    override suspend fun fetchSystemStatus(context: Context): SystemStatusInfo = withContext(Dispatchers.IO) {
        var dbStatus = "OK"
        val start = System.currentTimeMillis()
        val latencyMs: Long = try {
            withTimeout(8000) {
                firestore.collection("users").limit(1).get().await()
            }
            System.currentTimeMillis() - start
        } catch (_: Exception) {
            dbStatus = "Failed"
            System.currentTimeMillis() - start
        }

        val authEmail = FirebaseAuth.getInstance().currentUser?.email ?: "Not signed in"
        val appVersion = "${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})"

        val localCount = SignSampleLocalStore.loadLocal(context).size

        val cloudCount = try {
            withTimeout(8000) {
                firestore.collection("signSamples").count().get(com.google.firebase.firestore.AggregateSource.SERVER).await().count
            }
        } catch (_: Exception) {
            -1L
        }

        SystemStatusInfo(
            dbStatus = dbStatus,
            dbLatencyMs = latencyMs,
            authUserEmail = authEmail,
            appVersion = appVersion,
            localSamplesCount = localCount,
            cloudSamplesCount = cloudCount
        )
    }

    override suspend fun resyncSignSamples(context: Context): Int = withContext(Dispatchers.IO) {
        val matcherEngine = SignMatcherEngine(context)
        matcherEngine.loadSamples()
        matcherEngine.loadedCount
    }
}
