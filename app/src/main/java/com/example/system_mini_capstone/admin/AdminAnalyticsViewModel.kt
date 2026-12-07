package com.example.system_mini_capstone.admin

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.system_mini_capstone.admin.analytics.AnalyticsRepository
import com.example.system_mini_capstone.admin.analytics.AnalyticsRepositoryImpl
import com.example.system_mini_capstone.admin.analytics.PdfReportGenerator
import com.example.system_mini_capstone.admin.analytics.RealAnalyticsOverview
import com.example.system_mini_capstone.data.SessionManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class AnalyticsUiState(
    val overview: RealAnalyticsOverview = RealAnalyticsOverview(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isExportingPdf: Boolean = false,
    val statusMessage: String? = null
)

sealed interface AnalyticsEvent {
    data class PdfExported(val file: File) : AnalyticsEvent
    data class Error(val message: String) : AnalyticsEvent
}

class AdminAnalyticsViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: AnalyticsRepository = AnalyticsRepositoryImpl()
) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    private val _eventFlow = MutableSharedFlow<AnalyticsEvent>()
    val eventFlow: SharedFlow<AnalyticsEvent> = _eventFlow.asSharedFlow()

    init {
        loadAnalyticsData()
    }

    fun loadAnalyticsData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val overview = repository.fetchOverview()
                _uiState.update {
                    it.copy(
                        overview = overview,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to load analytics overview."
                    )
                }
            }
        }
    }

    fun exportPdf(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingPdf = true) }
            try {
                val adminEmail = sessionManager.getUserEmail() ?: "admin@signlink.app"
                val overview = _uiState.value.overview

                val pdfFile = PdfReportGenerator.generateReport(
                    context = context,
                    adminEmail = adminEmail,
                    overview = overview
                )

                _uiState.update {
                    it.copy(
                        isExportingPdf = false,
                        statusMessage = "PDF Report generated: ${pdfFile.name}"
                    )
                }
                _eventFlow.emit(AnalyticsEvent.PdfExported(pdfFile))
            } catch (e: Exception) {
                val error = "PDF Generation failed: ${e.localizedMessage ?: "Unknown error"}"
                _uiState.update { it.copy(isExportingPdf = false, statusMessage = error) }
                _eventFlow.emit(AnalyticsEvent.Error(error))
            }
        }
    }

    fun dismissStatus() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
