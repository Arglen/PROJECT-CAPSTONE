package com.example.system_mini_capstone.admin

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.system_mini_capstone.SignLinkBaseActivity
import com.example.system_mini_capstone.admin.analytics.RealAnalyticsOverview
import com.example.system_mini_capstone.ui.components.SignLinkBackButton
import com.example.system_mini_capstone.ui.components.SignLinkCard
import com.example.system_mini_capstone.ui.components.SignLinkSecondaryButton
import com.example.system_mini_capstone.ui.components.SignLinkTintedBanner
import com.example.system_mini_capstone.ui.theme.SignLinkColors
import com.example.system_mini_capstone.ui.theme.System_mini_capstoneTheme
import java.io.File

/**
 * Backend administrative module for viewing real-time app telemetry,
 * user counts, lesson status breakdown, and downloading automated PDF reports.
 */
class AdminAnalyticsActivity : SignLinkBaseActivity() {

    private val viewModel: AdminAnalyticsViewModel by viewModels()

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

                LaunchedEffect(Unit) {
                    viewModel.eventFlow.collect { event ->
                        when (event) {
                            is AnalyticsEvent.PdfExported -> {
                                Toast.makeText(
                                    this@AdminAnalyticsActivity,
                                    "Report saved: ${event.file.name}",
                                    Toast.LENGTH_LONG
                                ).show()
                                openOrSharePdf(event.file)
                            }
                            is AnalyticsEvent.Error -> {
                                snackbarHostState.showSnackbar(event.message)
                            }
                        }
                    }
                }

                AdminAnalyticsScreen(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onExportPdf = { viewModel.exportPdf(this@AdminAnalyticsActivity) },
                    onRetry = viewModel::loadAnalyticsData,
                    onDismissError = viewModel::dismissStatus,
                    onNavigateBack = { finish() }
                )
            }
        }
    }

    private fun openOrSharePdf(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                this,
                "${applicationContext.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
            }

            val chooser = Intent.createChooser(intent, "Open or Share Usage Report PDF")
            startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(this, "No PDF viewer installed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAnalyticsScreen(
    uiState: AnalyticsUiState,
    snackbarHostState: SnackbarHostState,
    onExportPdf: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Reports & Analytics", fontWeight = FontWeight.Bold) },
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
                        onClick = onExportPdf,
                        enabled = !uiState.isExportingPdf
                    ) {
                        if (uiState.isExportingPdf) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Download, contentDescription = "Export PDF")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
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
                // Overview Metrics Cards
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = "Firestore Real-Time Overview",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = SignLinkColors.onBackground
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Users Card
                            Surface(
                                modifier = Modifier.weight(1f).shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp)),
                                shape = RoundedCornerShape(20.dp),
                                color = SignLinkColors.surface
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(text = "Total Users", style = MaterialTheme.typography.labelMedium, color = SignLinkColors.secondaryText)
                                    Text(text = "${uiState.overview.totalUsers}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = SignLinkColors.primary)
                                    Text(text = "Admins: ${uiState.overview.adminsCount} | Learners: ${uiState.overview.learnersCount}", style = MaterialTheme.typography.bodySmall, color = SignLinkColors.secondaryText)
                                }
                            }

                            // Lessons Card
                            Surface(
                                modifier = Modifier.weight(1f).shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp)),
                                shape = RoundedCornerShape(20.dp),
                                color = SignLinkColors.surface
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(text = "Lessons Status", style = MaterialTheme.typography.labelMedium, color = SignLinkColors.secondaryText)
                                    Text(text = "Pub: ${uiState.overview.publishedLessonsCount}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = SignLinkColors.successGreen)
                                    Text(text = "Drafts: ${uiState.overview.draftLessonsCount}", style = MaterialTheme.typography.bodySmall, color = SignLinkColors.secondaryText)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Sign Samples Card
                            Surface(
                                modifier = Modifier.weight(1f).shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp)),
                                shape = RoundedCornerShape(20.dp),
                                color = SignLinkColors.surface
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(text = "Sign Samples", style = MaterialTheme.typography.labelMedium, color = SignLinkColors.secondaryText)
                                    Text(text = "${uiState.overview.totalSignSamples}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = SignLinkColors.accentPurple)
                                    Text(text = "Distinct signs: ${uiState.overview.distinctSignsCount}", style = MaterialTheme.typography.bodySmall, color = SignLinkColors.secondaryText)
                                }
                            }
                        }
                    }
                }

                // Recent Activity Logs Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Recent Admin Activity Logs",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = SignLinkColors.onBackground
                        )

                        if (uiState.overview.recentLogs.isEmpty()) {
                            SignLinkCard {
                                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    Text("No admin activity logs recorded yet.", color = SignLinkColors.secondaryText, textAlign = TextAlign.Center)
                                }
                            }
                        } else {
                            SignLinkCard {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    uiState.overview.recentLogs.forEach { log ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(text = log.action, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = SignLinkColors.onBackground)
                                                Text(text = log.adminEmail, style = MaterialTheme.typography.bodySmall, color = SignLinkColors.secondaryText)
                                            }
                                            Text(text = log.timeFormatted, style = MaterialTheme.typography.bodySmall, color = SignLinkColors.secondaryText)
                                        }
                                        HorizontalDivider(color = SignLinkColors.outline)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
