package com.sagar.scrollaware.services

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.sagar.scrollaware.MainActivity
import com.sagar.scrollaware.R
import kotlinx.coroutines.*

/**
 * Foreground Service responsible for monitoring app usage in the background.
 */
class AppMonitorService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private var monitorJob: Job? = null

    companion object {
        private const val TAG = "AppMonitorService"
        private const val CHANNEL_ID = "scrollaware_monitor"
        private const val NOTIFICATION_ID = 1
        
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service Created")
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startForegroundService()
            ACTION_STOP -> stopServiceInternal()
        }
        return START_STICKY // Ensures service restarts if killed by system
    }

    private fun startForegroundService() {
        Log.d(TAG, "Starting Foreground Service")
        
        val notification = createNotification("Monitoring usage...")
        startForeground(NOTIFICATION_ID, notification)
        
        MonitorState.setRunning(true)
        startMonitoringLoop()
    }

    private fun startMonitoringLoop() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            while (isActive) {
                // TODO: Implement actual usage check logic here in the next step
                Log.d(TAG, "Monitor Heartbeat: Checking usage...")
                delay(5000) // Poll every 5 seconds (Efficient for MVP)
            }
        }
    }

    private fun stopServiceInternal() {
        Log.d(TAG, "Stopping Service")
        MonitorState.setRunning(false)
        monitorJob?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotification(content: String): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ScrollAware Active")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // Placeholder icon
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Monitor Service Channel",
                NotificationManager.IMPORTANCE_LOW // Low importance = no sound/popup
            ).apply {
                description = "Used for the background monitoring service"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Service Destroyed")
        serviceScope.cancel()
        MonitorState.setRunning(false)
    }
}
