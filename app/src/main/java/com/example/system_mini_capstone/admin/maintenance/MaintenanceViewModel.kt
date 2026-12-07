package com.example.system_mini_capstone.admin.maintenance

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MaintenanceUiState(
    val statusInfo: SystemStatusInfo = SystemStatusInfo(),
    val isLoading: Boolean = false,
    val isResyncing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class MaintenanceViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: MaintenanceRepository = MaintenanceRepositoryImpl()
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(MaintenanceUiState())
    val uiState: StateFlow<MaintenanceUiState> = _uiState.asStateFlow()

    init {
        loadStatus()
    }

    fun loadStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val status = repository.fetchSystemStatus(getApplication())
                _uiState.update {
                    it.copy(
                        statusInfo = status,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to fetch system status."
                    )
                }
            }
        }
    }

    fun resyncSamples() {
        viewModelScope.launch {
            _uiState.update { it.copy(isResyncing = true, statusMessage = null) }
            try {
                val loadedCount = repository.resyncSignSamples(getApplication())
                val refreshedStatus = repository.fetchSystemStatus(getApplication())
                _uiState.update {
                    it.copy(
                        statusInfo = refreshedStatus,
                        isResyncing = false,
                        statusMessage = "Successfully re-synced $loadedCount sign samples from cloud."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isResyncing = false,
                        errorMessage = e.localizedMessage ?: "Failed to re-sync sign samples."
                    )
                }
            }
        }
    }

    fun dismissStatus() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
