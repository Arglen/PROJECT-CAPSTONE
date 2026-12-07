package com.example.system_mini_capstone.admin.users

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.system_mini_capstone.data.SessionManager
import com.example.system_mini_capstone.data.cloud.CloudSyncManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UserManagementUiState(
    val users: List<AdminUserAccount> = emptyList(),
    val filteredUsers: List<AdminUserAccount> = emptyList(),
    val searchQuery: String = "",
    val selectedRoleFilter: AccountRole? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class UserManagementViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: UserManagementRepository = UserManagementRepositoryImpl()
) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)
    private val cloudSyncManager = CloudSyncManager(application)
    private val currentAdminUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    private val _uiState = MutableStateFlow(UserManagementUiState())
    val uiState: StateFlow<UserManagementUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val users = repository.fetchUsers()
                _uiState.update {
                    it.copy(
                        users = users,
                        filteredUsers = applyUserFilters(users, it.searchQuery, it.selectedRoleFilter),
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to load users."
                    )
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                filteredUsers = applyUserFilters(it.users, query, it.selectedRoleFilter)
            )
        }
    }

    fun onRoleFilterChanged(role: AccountRole?) {
        _uiState.update {
            it.copy(
                selectedRoleFilter = role,
                filteredUsers = applyUserFilters(it.users, it.searchQuery, role)
            )
        }
    }

    fun updateUserRole(userId: String, targetEmail: String, newRole: AccountRole) {
        if (userId == currentAdminUid) {
            _uiState.update { it.copy(errorMessage = "You cannot change your own role") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.updateUserRole(userId, newRole)
            result.onSuccess {
                val adminEmail = sessionManager.getUserEmail() ?: "admin@signlink.app"
                cloudSyncManager.logAdminActivity(adminEmail, "ROLE_CHANGED", "Changed role for $targetEmail to ${newRole.name}")

                val allUsers = repository.fetchUsers()
                _uiState.update {
                    it.copy(
                        users = allUsers,
                        filteredUsers = applyUserFilters(allUsers, it.searchQuery, it.selectedRoleFilter),
                        isLoading = false,
                        statusMessage = "Successfully updated role for $targetEmail to ${newRole.label}"
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to update user role."
                    )
                }
            }
        }
    }

    fun dismissStatus() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun applyUserFilters(
        list: List<AdminUserAccount>,
        query: String,
        roleFilter: AccountRole?
    ): List<AdminUserAccount> {
        return list.filter { user ->
            val matchesQuery = query.isBlank() ||
                user.fullName.contains(query, ignoreCase = true) ||
                user.email.contains(query, ignoreCase = true)

            val matchesRole = roleFilter == null || user.role == roleFilter

            matchesQuery && matchesRole
        }
    }
}
