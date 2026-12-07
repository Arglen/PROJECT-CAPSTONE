package com.example.system_mini_capstone.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.system_mini_capstone.data.SessionManager
import com.example.system_mini_capstone.data.network.GoogleAuthHelper
import com.example.system_mini_capstone.data.network.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class DashboardNavTab {
    OVERVIEW,
    TRANSLATOR,
    ADMIN_PANEL,
    SETTINGS
}

data class DashboardFeatureItem(
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val isRestrictedToAdmin: Boolean = false,
    val routeAction: String
)

data class DashboardUiState(
    val userEmail: String = "",
    val username: String = "",
    val userRole: UserRole = UserRole.USER,
    val tokenPreview: String = "",
    val activeTab: DashboardNavTab = DashboardNavTab.OVERVIEW,
    val infoNotice: String? = null,
    val accessibleFeatures: List<DashboardFeatureItem> = emptyList(),
    val showLogoutDialog: Boolean = false
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboardData()
    }

    private fun loadDashboardData() {
        val email = sessionManager.getUserEmail() ?: "user@signlink.app"
        val username = sessionManager.getUsername() ?: email.substringBefore("@")
        val role = UserRole.fromString(sessionManager.getUserRole())
        val token = sessionManager.getAuthToken() ?: "No Token Stored"

        val allFeatures = listOf(
            DashboardFeatureItem(
                id = "realtime_translator",
                title = "Real-Time ASL Translator",
                description = "Translate sign language gestures using CameraX and MediaPipe Vision models.",
                iconEmoji = "📹",
                routeAction = "action_realtime_translator"
            ),
            DashboardFeatureItem(
                id = "gesture_dictionary",
                title = "Everyday Gesture Dictionary",
                description = "Browse standard sign language curriculum and step-by-step illustrations.",
                iconEmoji = "📚",
                routeAction = "action_gesture_dictionary"
            ),
            DashboardFeatureItem(
                id = "admin_model_telemetry",
                title = "Model Telemetry & Analytics",
                description = "Monitor inference latency, frame recognition accuracy, and usage reports.",
                iconEmoji = "📊",
                isRestrictedToAdmin = true,
                routeAction = "action_admin_telemetry"
            ),
            DashboardFeatureItem(
                id = "admin_gesture_studio",
                title = "Sign Customization Studio",
                description = "Calibrate and train new hand landmark vectors into the gesture recognition dictionary.",
                iconEmoji = "⚙️",
                isRestrictedToAdmin = true,
                routeAction = "action_admin_studio"
            ),
            DashboardFeatureItem(
                id = "admin_maintenance",
                title = "Support & Maintenance Utilities",
                description = "Server health telemetry (CPU/RAM/Uptime), automated system backups, and point-in-time recovery.",
                iconEmoji = "🛠️",
                isRestrictedToAdmin = true,
                routeAction = "action_admin_maintenance"
            ),
            DashboardFeatureItem(
                id = "sign_samples",
                title = "Sign Samples Studio",
                description = "Record 21-hand landmark vector samples for custom ASL sign recognition training.",
                iconEmoji = "📸",
                isRestrictedToAdmin = true,
                routeAction = "action_sign_samples"
            )
        )

        // Filter features by Role-Based Access Control (RBAC)
        val filteredFeatures = if (role == UserRole.ADMIN) {
            allFeatures
        } else {
            allFeatures.filter { !it.isRestrictedToAdmin }
        }

        _uiState.update {
            it.copy(
                userEmail = email,
                username = username,
                userRole = role,
                tokenPreview = token,
                accessibleFeatures = filteredFeatures
            )
        }
    }

    fun selectTab(tab: DashboardNavTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun promptLogout() {
        _uiState.update { it.copy(showLogoutDialog = true) }
    }

    fun dismissLogout() {
        _uiState.update { it.copy(showLogoutDialog = false) }
    }

    fun triggerAction(action: String) {
        _uiState.update {
            it.copy(infoNotice = "Triggered module: $action")
        }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(infoNotice = null) }
    }

    fun logout(): Boolean {
        try {
            GoogleAuthHelper.signOut(getApplication<Application>(), sessionManager)
        } catch (_: Exception) {
            sessionManager.clearSession()
        }
        return true
    }
}
