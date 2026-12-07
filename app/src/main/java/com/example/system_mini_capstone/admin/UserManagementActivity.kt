package com.example.system_mini_capstone.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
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
import com.example.system_mini_capstone.admin.users.AccountRole
import com.example.system_mini_capstone.admin.users.AdminUserAccount
import com.example.system_mini_capstone.admin.users.UserManagementUiState
import com.example.system_mini_capstone.admin.users.UserManagementViewModel
import com.example.system_mini_capstone.ui.components.SignLinkBackButton
import com.example.system_mini_capstone.ui.components.SignLinkSecondaryButton
import com.example.system_mini_capstone.ui.components.SignLinkTintedBanner
import com.example.system_mini_capstone.ui.theme.SignLinkColors
import com.example.system_mini_capstone.ui.theme.System_mini_capstoneTheme
import com.google.firebase.auth.FirebaseAuth

class UserManagementActivity : SignLinkBaseActivity() {

    private val viewModel: UserManagementViewModel by viewModels()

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
                val currentAdminUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

                LaunchedEffect(uiState.statusMessage) {
                    uiState.statusMessage?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        viewModel.dismissStatus()
                    }
                }

                UserManagementScreen(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    currentAdminUid = currentAdminUid,
                    onSearchQueryChanged = viewModel::onSearchQueryChanged,
                    onRoleFilterChanged = viewModel::onRoleFilterChanged,
                    onUpdateUserRole = viewModel::updateUserRole,
                    onRetry = viewModel::loadData,
                    onDismissError = viewModel::dismissStatus,
                    onNavigateBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManagementScreen(
    uiState: UserManagementUiState,
    snackbarHostState: SnackbarHostState,
    currentAdminUid: String,
    onSearchQueryChanged: (String) -> Unit,
    onRoleFilterChanged: (AccountRole?) -> Unit,
    onUpdateUserRole: (String, String, AccountRole) -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("User Management", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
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

            // Search Bar & Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = { Text("Search by name or email...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = uiState.selectedRoleFilter == null,
                            onClick = { onRoleFilterChanged(null) },
                            label = { Text("All (${uiState.users.size})") }
                        )
                        FilterChip(
                            selected = uiState.selectedRoleFilter == AccountRole.ADMIN,
                            onClick = { onRoleFilterChanged(AccountRole.ADMIN) },
                            label = { Text("Administrator (${uiState.users.count { it.role == AccountRole.ADMIN }})") }
                        )
                        FilterChip(
                            selected = uiState.selectedRoleFilter == AccountRole.USER,
                            onClick = { onRoleFilterChanged(AccountRole.USER) },
                            label = { Text("Learner (${uiState.users.count { it.role == AccountRole.USER }})") }
                        )
                    }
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
            } else if (uiState.filteredUsers.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = SignLinkColors.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "No users found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SignLinkColors.secondaryText,
                                textAlign = TextAlign.Center
                            )
                            if (uiState.errorMessage != null) {
                                SignLinkSecondaryButton(
                                    text = "Retry",
                                    onClick = onRetry
                                )
                            }
                        }
                    }
                }
            } else {
                items(uiState.filteredUsers, key = { it.userId }) { user ->
                    val isSelf = user.userId == currentAdminUid

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp), clip = false),
                        shape = RoundedCornerShape(24.dp),
                        color = SignLinkColors.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = user.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = SignLinkColors.onBackground
                                    )
                                    Text(
                                        text = user.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SignLinkColors.secondaryText
                                    )
                                }

                                // Role badge
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (user.role == AccountRole.ADMIN) SignLinkColors.purpleTint else SignLinkColors.blueTint
                                ) {
                                    Text(
                                        text = user.role.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (user.role == AccountRole.ADMIN) SignLinkColors.accentPurple else SignLinkColors.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = user.lastActiveFormatted,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SignLinkColors.secondaryText
                                )

                                if (isSelf) {
                                    Text(
                                        text = "You cannot change your own role",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SignLinkColors.secondaryText,
                                        fontWeight = FontWeight.Medium
                                    )
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val targetRole = if (user.role == AccountRole.ADMIN) AccountRole.USER else AccountRole.ADMIN
                                        Button(
                                            onClick = { onUpdateUserRole(user.userId, user.email, targetRole) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (user.role == AccountRole.ADMIN) SignLinkColors.warningAmber else SignLinkColors.primary
                                            )
                                        ) {
                                            Text(
                                                text = if (user.role == AccountRole.ADMIN) "Make Learner" else "Make Admin",
                                                fontSize = 12.sp
                                            )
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
}
