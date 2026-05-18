package com.sagar.scrollaware.ui.viewmodel

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sagar.scrollaware.data.AppUsage
import com.sagar.scrollaware.data.UsageRepository
import com.sagar.scrollaware.services.MonitorState
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel for the Usage screen.
 * Manages the state of usage statistics and permission status.
 */
class UsageViewModel(private val repository: UsageRepository, private val context: Context) : ViewModel() {

    private val _uiState = MutableStateFlow(UsageUiState())
    // Combine local state with the Global Service state
    val uiState: StateFlow<UsageUiState> = combine(_uiState, MonitorState.isServiceRunning) { state, isRunning ->
        state.copy(isMonitorRunning = isRunning)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UsageUiState())

    /**
     * Checks if the PACKAGE_USAGE_STATS permission is granted.
     */
    fun checkPermission() {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.noteOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        val granted = mode == AppOpsManager.MODE_ALLOWED
        _uiState.value = _uiState.value.copy(isPermissionGranted = granted)
        
        if (granted) {
            loadUsageStats()
        }
    }

    /**
     * Loads the top apps usage statistics.
     */
    fun loadUsageStats() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val topApps = repository.getTopApps(5)
                val totalTime = topApps.sumOf { it.usageTime }
                _uiState.value = _uiState.value.copy(
                    topApps = topApps,
                    totalUsageTime = totalTime,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }
}

/**
 * State representing the UI of the Usage screen.
 */
data class UsageUiState(
    val topApps: List<AppUsage> = emptyList(),
    val totalUsageTime: Long = 0L,
    val isLoading: Boolean = false,
    val isPermissionGranted: Boolean = false,
    val isMonitorRunning: Boolean = false,
    val error: String? = null
)
