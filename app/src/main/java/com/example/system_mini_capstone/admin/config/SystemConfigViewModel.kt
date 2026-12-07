package com.example.system_mini_capstone.admin.config

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SystemConfigUiState(
    val config: FullSystemConfig = FullSystemConfig(),
    val selectedSection: Int = 0,
    val isDirty: Boolean = false,
    val isSaving: Boolean = false,
    val statusMessage: String? = null
)

class SystemConfigViewModel(application: Application) : AndroidViewModel(application) {

    private val configManager = SystemConfigManager(application)

    private val _uiState = MutableStateFlow(SystemConfigUiState())
    val uiState: StateFlow<SystemConfigUiState> = _uiState.asStateFlow()

    init {
        loadConfiguration()
    }

    fun loadConfiguration() {
        val loaded = configManager.loadConfig()
        _uiState.update {
            it.copy(
                config = loaded,
                isDirty = false
            )
        }
    }

    fun selectSection(sectionIndex: Int) {
        _uiState.update { it.copy(selectedSection = sectionIndex) }
    }

    // 1. Gesture Vision Modifiers
    fun updateDetectionConfidence(value: Float) {
        _uiState.update {
            it.copy(
                config = it.config.copy(gestureConfig = it.config.gestureConfig.copy(minDetectionConfidence = value)),
                isDirty = true
            )
        }
    }

    fun updateTrackingConfidence(value: Float) {
        _uiState.update {
            it.copy(
                config = it.config.copy(gestureConfig = it.config.gestureConfig.copy(minTrackingConfidence = value)),
                isDirty = true
            )
        }
    }

    fun updatePresenceConfidence(value: Float) {
        _uiState.update {
            it.copy(
                config = it.config.copy(gestureConfig = it.config.gestureConfig.copy(minPresenceConfidence = value)),
                isDirty = true
            )
        }
    }

    fun updateDebounceFrames(frames: Int) {
        _uiState.update {
            it.copy(
                config = it.config.copy(gestureConfig = it.config.gestureConfig.copy(debounceFrameCount = frames)),
                isDirty = true
            )
        }
    }

    fun updateDetectTwoHands(detectTwo: Boolean) {
        _uiState.update {
            it.copy(
                config = it.config.copy(gestureConfig = it.config.gestureConfig.copy(detectTwoHands = detectTwo)),
                isDirty = true
            )
        }
    }

    // 2. Feature Flags Modifiers
    fun updateAutoPronounceTts(enabled: Boolean) {
        _uiState.update {
            it.copy(
                config = it.config.copy(featureToggles = it.config.featureToggles.copy(autoPronounceTts = enabled)),
                isDirty = true
            )
        }
    }

    fun updateDrawSkeleton(enabled: Boolean) {
        _uiState.update {
            it.copy(
                config = it.config.copy(featureToggles = it.config.featureToggles.copy(drawHandLandmarkSkeleton = enabled)),
                isDirty = true
            )
        }
    }

    fun updateExperimentalGestures(enabled: Boolean) {
        _uiState.update {
            it.copy(
                config = it.config.copy(featureToggles = it.config.featureToggles.copy(enableExperimentalGestures = enabled)),
                isDirty = true
            )
        }
    }

    fun updateOfflineMl(enabled: Boolean) {
        _uiState.update {
            it.copy(
                config = it.config.copy(featureToggles = it.config.featureToggles.copy(offlineMlFallback = enabled)),
                isDirty = true
            )
        }
    }

    fun saveChanges() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            configManager.saveConfig(_uiState.value.config)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    isDirty = false,
                    statusMessage = "System configuration saved successfully."
                )
            }
        }
    }

    fun restoreFactoryDefaults() {
        viewModelScope.launch {
            val defaults = configManager.resetToDefaults()
            _uiState.update {
                it.copy(
                    config = defaults,
                    isDirty = false,
                    statusMessage = "Restored factory default settings."
                )
            }
        }
    }

    fun dismissStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
