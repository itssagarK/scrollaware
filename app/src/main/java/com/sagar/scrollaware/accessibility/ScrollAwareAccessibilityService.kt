package com.sagar.scrollaware.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.util.Log
import com.sagar.scrollaware.data.AnalyticsRepository
import com.sagar.scrollaware.data.local.ScrollAwareDatabase
import com.sagar.scrollaware.monitoring.MonitorState
import com.sagar.scrollaware.tracking.ReelDetectionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * AccessibilityService that monitors app switches and scroll events.
 * This provides high-fidelity behavioral data without constant polling.
 */
class ScrollAwareAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var analyticsRepository: AnalyticsRepository
    private lateinit var reelEngine: ReelDetectionEngine

    companion object {
        private const val TAG = "ScrollAwareAccessibility"
        
        // Throttle scroll events to prevent performance impact (one every 500ms per app)
        private const val SCROLL_THROTTLE_MS = 500L
    }

    private val lastScrollTimes = mutableMapOf<String, Long>()

    override fun onCreate() {
        super.onCreate()
        val database = ScrollAwareDatabase.getDatabase(this)
        analyticsRepository = AnalyticsRepository(this, database.usageDao())
        
        reelEngine = ReelDetectionEngine { finalizedSession ->
            serviceScope.launch {
                analyticsRepository.saveReelSession(finalizedSession)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return
        
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                handleAppSwitch(packageName)
            }
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (MonitorState.TARGET_PACKAGES.contains(packageName)) {
                    handleScroll(packageName)
                }
            }
        }
    }

    private fun handleAppSwitch(packageName: String) {
        Log.d(TAG, "App Switch Detected: $packageName")
        MonitorState.setCurrentApp(packageName)
        reelEngine.onAppSwitch(packageName)
    }

    private fun handleScroll(packageName: String) {
        val currentTime = System.currentTimeMillis()
        val lastScrollTime = lastScrollTimes[packageName] ?: 0L
        
        if (currentTime - lastScrollTime > SCROLL_THROTTLE_MS) {
            lastScrollTimes[packageName] = currentTime
            reelEngine.onScrollDetected(packageName)
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "Service Interrupted")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "Accessibility Service Connected")
    }
}
