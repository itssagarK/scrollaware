package com.sagar.scrollaware.monitoring

import android.app.*
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.sagar.scrollaware.MainActivity
import com.sagar.scrollaware.R
import com.sagar.scrollaware.data.AnalyticsRepository
import com.sagar.scrollaware.data.local.ScrollAwareDatabase
import com.sagar.scrollaware.ui.overlay.OverlayManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

/**
 * Foreground Service responsible for monitoring app usage in the background.
 * This service runs continuously to track foreground app changes.
 */
class AppMonitorService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var monitorJob: Job? = null
    
    private lateinit var overlayManager: OverlayManager
    private lateinit var interventionEngine: InterventionEngine
    private lateinit var analyticsRepository: AnalyticsRepository

    companion object {
        private const val TAG = "AppMonitorService"
        private const val CHANNEL_ID = "scrollaware_monitor"
        private const val NOTIFICATION_ID = 101
        
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "Service Created: Initializing notification channel")
        createNotificationChannel()
        
        overlayManager = OverlayManager(this)
        interventionEngine = InterventionEngine(this, overlayManager)
        
        val database = ScrollAwareDatabase.getDatabase(this)
        analyticsRepository = AnalyticsRepository(this, database.usageDao())
        
        setupInterventionObserver()
    }

    private fun setupInterventionObserver() {
        serviceScope.launch {
            MonitorState.currentApp.collectLatest { currentApp ->
                if (currentApp != null && MonitorState.TARGET_PACKAGES.contains(currentApp)) {
                    interventionEngine.onAppForegrounded(currentApp)
                } else {
                    interventionEngine.onAppBackgrounded()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        Log.d(TAG, "onStartCommand: Received action $action")
        
        when (action) {
            ACTION_START -> startForegroundService()
            ACTION_STOP -> {
                Log.i(TAG, "Action Stop received")
                stopServiceInternal()
            }
            else -> {
                // If the system restarts the service (START_STICKY), start monitoring
                if (MonitorState.isServiceRunning.value) {
                    startForegroundService()
                } else {
                    stopSelf()
                }
            }
        }
        
        return START_STICKY // Ensures service restarts if killed by system
    }

    private fun startForegroundService() {
        Log.i(TAG, "Starting Foreground Service")
        
        val notification = createNotification("Initializing monitor...")
        
        // Android 14 (API 34) requires specifying foreground service type
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_NONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            
            MonitorState.setRunning(true)
            startMonitoringLoop()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start foreground service", e)
        }
    }

    private fun startMonitoringLoop() {
        if (monitorJob?.isActive == true) return
        
        Log.d(TAG, "Starting usage monitoring loop")
        monitorJob = serviceScope.launch {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            var lastApp: String? = null
            
            while (isActive) {
                try {
                    val endTime = System.currentTimeMillis()
                    val startTime = endTime - 10000 // Check last 10 seconds
                    
                    val stats = usageStatsManager.queryUsageStats(
                        UsageStatsManager.INTERVAL_BEST,
                        startTime,
                        endTime
                    )
                    
                    if (stats != null && stats.isNotEmpty()) {
                        // Find the app with the most recent usage
                        val currentApp = stats.maxByOrNull { it.lastTimeUsed }?.packageName
                        
                        if (currentApp != null && currentApp != lastApp) {
                            if (currentApp != packageName) {
                                val friendlyName = try {
                                    val appInfo = packageManager.getApplicationInfo(currentApp, 0)
                                    packageManager.getApplicationLabel(appInfo).toString()
                                } catch (e: Exception) {
                                    currentApp
                                }
                                Log.d(TAG, "Foreground App: $friendlyName ($currentApp)")
                                MonitorState.setCurrentApp(currentApp)
                                updateNotification("Currently using: $friendlyName")
                            } else {
                                // Don't log or show the app itself as the foreground app
                                MonitorState.setCurrentApp(null)
                                updateNotification("Monitoring active")
                            }
                            lastApp = currentApp
                        }
                        
                        // Evaluate for interventions if a target app is foregrounded
                        if (currentApp != null && MonitorState.TARGET_PACKAGES.contains(currentApp)) {
                            val reelsCount = analyticsRepository.getDailyReelsCountSync()
                            interventionEngine.evaluate(currentApp, reelsCount)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error in monitoring loop", e)
                }
                
                // Polling interval: 3 seconds for balance between responsiveness and battery
                delay(3000)
            }
        }
    }

    private fun updateNotification(content: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification(content))
    }

    private fun stopServiceInternal() {
        Log.i(TAG, "Stopping Service and cleaning up resources")
        MonitorState.setRunning(false)
        MonitorState.setCurrentApp(null)
        monitorJob?.cancel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun createNotification(content: String): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Add a "Stop" action directly in the notification
        val stopIntent = Intent(this, AppMonitorService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ScrollAware Monitoring")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true) // Don't ping on every update
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(Notification.CATEGORY_SERVICE)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Monitoring", stopPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "App Usage Monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows active app monitoring status"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        Log.i(TAG, "Service Destroyed")
        serviceScope.cancel()
        MonitorState.setRunning(false)
        super.onDestroy()
    }
}
