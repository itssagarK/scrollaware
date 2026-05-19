package com.sagar.scrollaware.ui.viewmodel

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sagar.scrollaware.data.AnalyticsRepository
import com.sagar.scrollaware.data.AppUsage
import com.sagar.scrollaware.data.UsageRepository
import com.sagar.scrollaware.data.local.entities.ReminderEntity
import com.sagar.scrollaware.data.local.entities.GoalEntity
import com.sagar.scrollaware.monitoring.MonitorState
import com.sagar.scrollaware.monitoring.AppMonitorService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel for the Usage and Analytics screens.
 */
class UsageViewModel(
    private val usageRepository: UsageRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsageUiState())
    
    val uiState: StateFlow<UsageUiState> = combine(
        listOf(
            _uiState, 
            MonitorState.isServiceRunning,
            MonitorState.currentApp,
            analyticsRepository.getDailyReelsCount(),
            analyticsRepository.getGoal(),
            analyticsRepository.getAllReminders()
        )
    ) { args ->
        val state = args[0] as UsageUiState
        val isRunning = args[1] as Boolean
        val currentAppPackage = args[2] as String?
        val dailyReels = args[3] as Int?
        val goal = args[4] as GoalEntity?
        val reminders = args[5] as List<ReminderEntity>
        
        val friendlyAppName = currentAppPackage?.let { packageName ->
            try {
                val packageManager = context.packageManager
                val appInfo = packageManager.getApplicationInfo(packageName, 0)
                packageManager.getApplicationLabel(appInfo).toString()
            } catch (e: Exception) {
                packageName
            }
        }
        
        state.copy(
            isMonitorRunning = isRunning,
            currentApp = friendlyAppName,
            dailyReelsWatched = dailyReels ?: 0,
            currentGoal = goal?.goalText,
            isFocusModeEnabled = goal?.isFocusModeEnabled ?: false,
            reminders = reminders
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UsageUiState())

    init {
        checkPermission()
        loadAnalytics(7) // Load weekly analytics by default
    }

    fun setGoal(goalText: String, isFocusMode: Boolean) {
        viewModelScope.launch {
            analyticsRepository.setGoal(goalText, isFocusMode)
        }
    }

    fun loadAnalytics(days: Int) {
        viewModelScope.launch {
            val summary = analyticsRepository.getAnalyticsSummary(days)
            _uiState.update { it.copy(analyticsSummary = summary) }
        }
    }

    fun addReminder(hour: Int, minute: Int, label: String, days: String) {
        viewModelScope.launch {
            analyticsRepository.addReminder(hour, minute, label, days)
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            analyticsRepository.deleteReminder(reminder)
        }
    }

    fun startMonitor() {
        val intent = Intent(context, AppMonitorService::class.java).apply {
            action = AppMonitorService.ACTION_START
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stopMonitor() {
        val intent = Intent(context, AppMonitorService::class.java).apply {
            action = AppMonitorService.ACTION_STOP
        }
        context.startService(intent)
    }

    fun checkPermission() {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.noteOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        val granted = mode == AppOpsManager.MODE_ALLOWED
        val accessibilityEnabled = isAccessibilityServiceEnabled()
        val overlayGranted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            android.provider.Settings.canDrawOverlays(context)
        } else {
            true
        }
        
        _uiState.update { it.copy(
            isPermissionGranted = granted,
            isAccessibilityEnabled = accessibilityEnabled,
            isOverlayPermissionGranted = overlayGranted
        ) }
        
        if (granted) {
            loadUsageStats()
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponentName = android.content.ComponentName(context, com.sagar.scrollaware.accessibility.ScrollAwareAccessibilityService::class.java)
        val enabledServices = android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        
        val colonSplitter = android.text.TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)
        while (colonSplitter.hasNext()) {
            val componentName = colonSplitter.next()
            if (componentName.equals(expectedComponentName.flattenToString(), ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    fun loadUsageStats() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val topApps = usageRepository.getTopApps(10)
                val totalTime = usageRepository.getTotalUsageTime()
                _uiState.update { it.copy(
                    topApps = topApps,
                    totalUsageTime = totalTime,
                    isLoading = false
                ) }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    error = e.message
                ) }
            }
        }
    }
}

data class UsageUiState(
    val topApps: List<AppUsage> = emptyList(),
    val totalUsageTime: Long = 0L,
    val dailyReelsWatched: Int = 0,
    val isLoading: Boolean = false,
    val isPermissionGranted: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isOverlayPermissionGranted: Boolean = false,
    val isMonitorRunning: Boolean = false,
    val currentApp: String? = null,
    val currentGoal: String? = null,
    val isFocusModeEnabled: Boolean = false,
    val reminders: List<ReminderEntity> = emptyList(),
    val analyticsSummary: AnalyticsRepository.AnalyticsSummary? = null,
    val error: String? = null
)
