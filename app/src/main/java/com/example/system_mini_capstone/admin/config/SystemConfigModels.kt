package com.example.system_mini_capstone.admin.config

/**
 * Camera gesture detection sensitivity thresholds for MediaPipe Hand Landmarker.
 */
data class CameraGestureConfig(
    val minDetectionConfidence: Float = 0.60f,
    val minTrackingConfidence: Float = 0.60f,
    val minPresenceConfidence: Float = 0.60f,
    val debounceFrameCount: Int = 6,
    val detectTwoHands: Boolean = false
)

/**
 * Dynamic feature toggles enabled across mobile application instances.
 */
data class FeatureTogglesConfig(
    val autoPronounceTts: Boolean = true,
    val drawHandLandmarkSkeleton: Boolean = true,
    val enableExperimentalGestures: Boolean = false,
    val offlineMlFallback: Boolean = true
)

/**
 * Composite container for active administrative configuration domains.
 */
data class FullSystemConfig(
    val gestureConfig: CameraGestureConfig = CameraGestureConfig(),
    val featureToggles: FeatureTogglesConfig = FeatureTogglesConfig()
)
