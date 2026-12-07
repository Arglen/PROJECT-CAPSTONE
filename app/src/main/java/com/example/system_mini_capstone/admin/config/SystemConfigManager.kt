package com.example.system_mini_capstone.admin.config

import android.content.Context
import android.content.SharedPreferences

/**
 * Manages persistent storage and retrieval of active administrative system configuration parameters.
 */
class SystemConfigManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(): FullSystemConfig {
        val gestureConfig = CameraGestureConfig(
            minDetectionConfidence = prefs.getFloat(KEY_GESTURE_MIN_DETECTION, 0.60f),
            minTrackingConfidence = prefs.getFloat(KEY_GESTURE_MIN_TRACKING, 0.60f),
            minPresenceConfidence = prefs.getFloat(KEY_GESTURE_MIN_PRESENCE, 0.60f),
            debounceFrameCount = prefs.getInt(KEY_GESTURE_DEBOUNCE_FRAMES, 6),
            detectTwoHands = prefs.getBoolean(KEY_GESTURE_TWO_HANDS, false)
        )

        val featureToggles = FeatureTogglesConfig(
            autoPronounceTts = prefs.getBoolean(KEY_TOGGLE_TTS, true),
            drawHandLandmarkSkeleton = prefs.getBoolean(KEY_TOGGLE_SKELETON, true),
            enableExperimentalGestures = prefs.getBoolean(KEY_TOGGLE_EXPERIMENTAL, false),
            offlineMlFallback = prefs.getBoolean(KEY_TOGGLE_OFFLINE_ML, true)
        )

        return FullSystemConfig(
            gestureConfig = gestureConfig,
            featureToggles = featureToggles
        )
    }

    fun saveConfig(config: FullSystemConfig) {
        prefs.edit().apply {
            // 1. Gesture Vision
            putFloat(KEY_GESTURE_MIN_DETECTION, config.gestureConfig.minDetectionConfidence)
            putFloat(KEY_GESTURE_MIN_TRACKING, config.gestureConfig.minTrackingConfidence)
            putFloat(KEY_GESTURE_MIN_PRESENCE, config.gestureConfig.minPresenceConfidence)
            putInt(KEY_GESTURE_DEBOUNCE_FRAMES, config.gestureConfig.debounceFrameCount)
            putBoolean(KEY_GESTURE_TWO_HANDS, config.gestureConfig.detectTwoHands)

            // 2. Feature Flags
            putBoolean(KEY_TOGGLE_TTS, config.featureToggles.autoPronounceTts)
            putBoolean(KEY_TOGGLE_SKELETON, config.featureToggles.drawHandLandmarkSkeleton)
            putBoolean(KEY_TOGGLE_EXPERIMENTAL, config.featureToggles.enableExperimentalGestures)
            putBoolean(KEY_TOGGLE_OFFLINE_ML, config.featureToggles.offlineMlFallback)

            apply()
        }
    }

    fun resetToDefaults(): FullSystemConfig {
        val defaultConfig = FullSystemConfig()
        saveConfig(defaultConfig)
        return defaultConfig
    }

    companion object {
        private const val PREFS_NAME = "signlink_system_config_prefs"

        private const val KEY_GESTURE_MIN_DETECTION = "key_gesture_min_detection"
        private const val KEY_GESTURE_MIN_TRACKING = "key_gesture_min_tracking"
        private const val KEY_GESTURE_MIN_PRESENCE = "key_gesture_min_presence"
        private const val KEY_GESTURE_DEBOUNCE_FRAMES = "key_gesture_debounce_frames"
        private const val KEY_GESTURE_TWO_HANDS = "key_gesture_two_hands"

        private const val KEY_TOGGLE_TTS = "key_toggle_tts"
        private const val KEY_TOGGLE_SKELETON = "key_toggle_skeleton"
        private const val KEY_TOGGLE_EXPERIMENTAL = "key_toggle_experimental"
        private const val KEY_TOGGLE_OFFLINE_ML = "key_toggle_offline_ml"
    }
}
