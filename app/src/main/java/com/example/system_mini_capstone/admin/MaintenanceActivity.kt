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
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system_mini_capstone.SignLinkBaseActivity
import com.example.system_mini_capstone.admin.maintenance.MaintenanceUiState
import com.example.system_mini_capstone.admin.maintenance.MaintenanceViewModel
import com.example.system_mini_capstone.ui.components.SignLinkBackButton
import com.example.system_mini_capstone.ui.components.SignLinkCard
import com.example.system_mini_capstone.ui.components.SignLinkPrimaryButton
import com.example.system_mini_capstone.ui.components.SignLinkTintedBanner
import com.example.system_mini_capstone.ui.theme.SignLinkColors
import com.example.system_mini_capstone.ui.theme.System_mini_capstoneTheme

/**
 * Administrative support and maintenance activity for cloud database status monitoring
 * and local sign samples synchronization.
 */
class MaintenanceActivity : SignLinkBaseActivity() {

    private val viewModel: MaintenanceViewModel by viewModels()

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

                MaintenanceScreen(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onRefresh = viewModel::loadStatus,
                    onResyncSamples = viewModel::resyncSamples,
                    onDismissError = viewModel::dismissStatus,
                    onNavigateBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceScreen(
    uiState: MaintenanceUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onResyncSamples: () -> Unit,
    onDismissError: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("System & Maintenance", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isLoading && !uiState.isResyncing
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh status")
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
            // Error banner
            if (uiState.errorMessage != null) {
                item {
                    SignLinkTintedBanner(
                        text = uiState.errorMessage!!,
                        containerColor = SignLinkColors.errorTint,
                        contentColor = SignLinkColors.error,
                        icon = {
                            TextButton(onClick = onDismissError) {
                                Text("Dismiss", color = SignLinkColors.error)
                            }
                        }
                    )
                }
            }

            if (uiState.isLoading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                // System Status Card
                item {
                    SignLinkCard {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "System Status",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = SignLinkColors.onBackground
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (uiState.statusInfo.dbStatus == "OK") SignLinkColors.successTint else SignLinkColors.errorTint
                                ) {
                                    Text(
                                        text = "Database: ${uiState.statusInfo.dbStatus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (uiState.statusInfo.dbStatus == "OK") SignLinkColors.successGreen else SignLinkColors.error,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = SignLinkColors.outline)

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatusRow(label = "Database Engine", value = "Cloud Firestore")
                                StatusRow(label = "Firestore Latency", value = "${uiState.statusInfo.dbLatencyMs} ms")
                                StatusRow(label = "Firebase Authentication", value = uiState.statusInfo.authUserEmail)
                                StatusRow(label = "App Version", value = uiState.statusInfo.appVersion)
                                StatusRow(label = "Sign Samples (Local / Cloud)", value = "${uiState.statusInfo.localSamplesCount} local / ${uiState.statusInfo.cloudSamplesCount} cloud")
                            }
                        }
                    }
                }

                // Maintenance Action: Re-sync sign samples from cloud
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Cloud Maintenance",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = SignLinkColors.onBackground
                        )

                        SignLinkPrimaryButton(
                            text = "Re-sync sign samples from cloud",
                            onClick = onResyncSamples,
                            isLoading = uiState.isResyncing
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatusRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = SignLinkColors.secondaryText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = SignLinkColors.onBackground
        )
    }
}
