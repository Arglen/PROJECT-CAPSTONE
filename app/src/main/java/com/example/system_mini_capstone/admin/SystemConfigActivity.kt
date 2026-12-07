package com.example.system_mini_capstone.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system_mini_capstone.SignLinkBaseActivity
import com.example.system_mini_capstone.admin.config.SystemConfigUiState
import com.example.system_mini_capstone.admin.config.SystemConfigViewModel
import com.example.system_mini_capstone.ui.components.SignLinkBackButton
import com.example.system_mini_capstone.ui.components.SignLinkCard
import com.example.system_mini_capstone.ui.components.SignLinkPrimaryButton
import com.example.system_mini_capstone.ui.components.SignLinkSecondaryButton
import com.example.system_mini_capstone.ui.components.SignLinkTintedBanner
import com.example.system_mini_capstone.ui.theme.SignLinkColors
import com.example.system_mini_capstone.ui.theme.System_mini_capstoneTheme

/**
 * Administrative configuration panel for tuning active camera vision thresholds and dynamic feature flags.
 */
class SystemConfigActivity : SignLinkBaseActivity() {

    private val viewModel: SystemConfigViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (com.example.system_mini_capstone.data.SessionManager(this).getUserRole() != "ADMIN") {
            android.util.Log.w("AdminGuard", "Unauthorized access attempt to ${this::class.java.simpleName}. Redirecting.")
            val intent = android.content.Intent(this, com.example.system_mini_capstone.DashboardActivity::class.java).apply {
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
            return
        }

        setContent {
            System_mini_capstoneTheme {
                val uiState by viewModel.uiState.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(uiState.statusMessage) {
                    uiState.statusMessage?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        viewModel.dismissStatus()
                    }
                }

                SystemConfigScreen(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onUpdateDetectionConfidence = viewModel::updateDetectionConfidence,
                    onUpdateTrackingConfidence = viewModel::updateTrackingConfidence,
                    onUpdatePresenceConfidence = viewModel::updatePresenceConfidence,
                    onUpdateDetectTwoHands = viewModel::updateDetectTwoHands,
                    onUpdateAutoPronounceTts = viewModel::updateAutoPronounceTts,
                    onUpdateDrawSkeleton = viewModel::updateDrawSkeleton,
                    onUpdateExperimentalGestures = viewModel::updateExperimentalGestures,
                    onUpdateOfflineMl = viewModel::updateOfflineMl,
                    onSaveChanges = viewModel::saveChanges,
                    onRestoreDefaults = viewModel::restoreFactoryDefaults,
                    onNavigateBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemConfigScreen(
    uiState: SystemConfigUiState,
    snackbarHostState: SnackbarHostState,
    onUpdateDetectionConfidence: (Float) -> Unit,
    onUpdateTrackingConfidence: (Float) -> Unit,
    onUpdatePresenceConfidence: (Float) -> Unit,
    onUpdateDetectTwoHands: (Boolean) -> Unit,
    onUpdateAutoPronounceTts: (Boolean) -> Unit,
    onUpdateDrawSkeleton: (Boolean) -> Unit,
    onUpdateExperimentalGestures: (Boolean) -> Unit,
    onUpdateOfflineMl: (Boolean) -> Unit,
    onSaveChanges: () -> Unit,
    onRestoreDefaults: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Restore Factory Defaults") },
            text = { Text("Are you sure you want to reset all vision thresholds and feature flags to factory default settings?") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onRestoreDefaults()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset All")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("System Configuration", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(SignLinkColors.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Vision & Feature Settings",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = SignLinkColors.onBackground
                        )
                        Text(
                            text = "Tune active hand detection sensitivity and runtime flags.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SignLinkColors.secondaryText
                        )
                    }
                }
            }

            // 1. Camera Gesture Config Section
            item {
                SignLinkCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Camera Gesture Vision",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = SignLinkColors.onBackground
                        )

                        Text(
                            text = "Min Detection Confidence: ${(uiState.config.gestureConfig.minDetectionConfidence * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SignLinkColors.secondaryText
                        )
                        Slider(
                            value = uiState.config.gestureConfig.minDetectionConfidence,
                            onValueChange = onUpdateDetectionConfidence,
                            valueRange = 0.4f..0.9f
                        )

                        Text(
                            text = "Min Tracking Confidence: ${(uiState.config.gestureConfig.minTrackingConfidence * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SignLinkColors.secondaryText
                        )
                        Slider(
                            value = uiState.config.gestureConfig.minTrackingConfidence,
                            onValueChange = onUpdateTrackingConfidence,
                            valueRange = 0.4f..0.9f
                        )

                        Text(
                            text = "Min Presence Confidence: ${(uiState.config.gestureConfig.minPresenceConfidence * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SignLinkColors.secondaryText
                        )
                        Slider(
                            value = uiState.config.gestureConfig.minPresenceConfidence,
                            onValueChange = onUpdatePresenceConfidence,
                            valueRange = 0.4f..0.9f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Detect Two Hands", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SignLinkColors.onBackground)
                                Text("Enable MediaPipe dual-hand landmark processing", style = MaterialTheme.typography.bodySmall, color = SignLinkColors.secondaryText)
                            }
                            Switch(
                                checked = uiState.config.gestureConfig.detectTwoHands,
                                onCheckedChange = onUpdateDetectTwoHands
                            )
                        }
                    }
                }
            }

            // 2. Feature Toggles Section
            item {
                SignLinkCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Runtime Feature Toggles",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = SignLinkColors.onBackground
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto Pronounce TTS", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SignLinkColors.onBackground)
                                Text("Automatically speak recognized signs aloud", style = MaterialTheme.typography.bodySmall, color = SignLinkColors.secondaryText)
                            }
                            Switch(
                                checked = uiState.config.featureToggles.autoPronounceTts,
                                onCheckedChange = onUpdateAutoPronounceTts
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Draw Hand Skeleton", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SignLinkColors.onBackground)
                                Text("Render MediaPipe 21-node landmarks on camera feed", style = MaterialTheme.typography.bodySmall, color = SignLinkColors.secondaryText)
                            }
                            Switch(
                                checked = uiState.config.featureToggles.drawHandLandmarkSkeleton,
                                onCheckedChange = onUpdateDrawSkeleton
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Experimental Gestures", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SignLinkColors.onBackground)
                                Text("Enable beta gesture classifier models", style = MaterialTheme.typography.bodySmall, color = SignLinkColors.secondaryText)
                            }
                            Switch(
                                checked = uiState.config.featureToggles.enableExperimentalGestures,
                                onCheckedChange = onUpdateExperimentalGestures
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Offline ML Fallback", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SignLinkColors.onBackground)
                                Text("Use local heuristic classifier when cloud is unreachable", style = MaterialTheme.typography.bodySmall, color = SignLinkColors.secondaryText)
                            }
                            Switch(
                                checked = uiState.config.featureToggles.offlineMlFallback,
                                onCheckedChange = onUpdateOfflineMl
                            )
                        }
                    }
                }
            }

            // Save & Reset Buttons
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SignLinkPrimaryButton(
                        text = "Save Configuration",
                        onClick = onSaveChanges,
                        isLoading = uiState.isSaving
                    )
                    SignLinkSecondaryButton(
                        text = "Restore Factory Defaults",
                        onClick = { showResetDialog = true }
                    )
                }
            }
        }
    }
}
