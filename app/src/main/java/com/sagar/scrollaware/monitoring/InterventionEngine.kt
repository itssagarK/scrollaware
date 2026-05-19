package com.sagar.scrollaware.monitoring

import android.content.Context
import android.content.Intent
import android.util.Log
import com.sagar.scrollaware.ui.overlay.OverlayManager
import com.sagar.scrollaware.ui.overlay.SoftReminderBanner
import com.sagar.scrollaware.ui.overlay.IntentPopup
import com.sagar.scrollaware.ui.overlay.CooldownLock
import com.sagar.scrollaware.data.AnalyticsRepository
import com.sagar.scrollaware.data.local.ScrollAwareDatabase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Rules engine that decides when and how to intervene in the user's scrolling.
 * Implements a Gradual Escalation strategy with Goal-awareness.
 */
class InterventionEngine(
    private val context: Context,
    private val overlayManager: OverlayManager
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var cooldownJob: Job? = null
    private val analyticsRepository: AnalyticsRepository by lazy {
        AnalyticsRepository(context, ScrollAwareDatabase.getDatabase(context).usageDao())
    }

    
    private val _interventionLevel = MutableStateFlow(0)
    val interventionLevel = _interventionLevel.asStateFlow()

    private var sessionStartTime = 0L
    private var lastInterventionTime = 0L
    private var snoozeCount = 0

    companion object {
        private const val TAG = "InterventionEngine"
        
        // Base Thresholds
        private const val LEVEL_1_THRESHOLD_MS = 10 * 60 * 1000L // 10 mins
        private const val LEVEL_2_THRESHOLD_MS = 20 * 60 * 1000L // 20 mins
        private const val SNOOZE_DURATION_MS = 5 * 60 * 1000L    // 5 mins
        private const val COOLDOWN_DURATION_SEC = 60             // 1 min
    }

    fun onAppForegrounded(packageName: String) {
        if (sessionStartTime == 0L) {
            sessionStartTime = System.currentTimeMillis()
            Log.d(TAG, "New Session Started for $packageName")
        }
    }

    fun onAppBackgrounded() {
        Log.d(TAG, "Session Ended. Resetting thresholds.")
        sessionStartTime = 0L
        lastInterventionTime = 0L
        snoozeCount = 0
        _interventionLevel.value = 0
        overlayManager.removeOverlay()
        cooldownJob?.cancel()
    }

    fun evaluate(currentApp: String, reelsCount: Int) {
        scope.launch {
            val goalEntity = analyticsRepository.getGoalSync()
            val isFocusMode = goalEntity?.isFocusModeEnabled ?: false
            
            // Smart Timing: Halve thresholds if in Focus Mode
            val l1Threshold = if (isFocusMode) LEVEL_1_THRESHOLD_MS / 2 else LEVEL_1_THRESHOLD_MS
            val l2Threshold = if (isFocusMode) LEVEL_2_THRESHOLD_MS / 2 else LEVEL_2_THRESHOLD_MS

            val currentTime = System.currentTimeMillis()
            val sessionDuration = currentTime - sessionStartTime
            
            // Don't intervene if we just showed something recently (snooze period)
            if (currentTime - lastInterventionTime < SNOOZE_DURATION_MS && _interventionLevel.value > 0) {
                return@launch
            }

            when {
                // Level 3: Cooldown Lock (if snoozed too many times or extreme usage)
                snoozeCount >= 3 || sessionDuration > l2Threshold * 2 -> {
                    if (_interventionLevel.value != 3) triggerLevel3()
                }
                
                // Level 2: Intent Popup
                sessionDuration > l2Threshold -> {
                    if (_interventionLevel.value < 2) triggerLevel2(reelsCount, sessionDuration, goalEntity?.goalText)
                }
                
                // Level 1: Soft Reminder
                sessionDuration > l1Threshold -> {
                    if (_interventionLevel.value < 1) triggerLevel1(sessionDuration)
                }
            }
        }
    }

    private fun triggerLevel1(durationMs: Long) {
        Log.i(TAG, "Triggering Level 1 Intervention")
        _interventionLevel.value = 1
        lastInterventionTime = System.currentTimeMillis()
        
        val mins = durationMs / 60000
        overlayManager.showBannerOverlay {
            SoftReminderBanner(
                message = "You've been scrolling for $mins minutes. Time for a quick stretch?",
                onDismiss = {
                    overlayManager.removeOverlay()
                }
            )
        }
    }

    private fun triggerLevel2(reelsCount: Int, durationMs: Long, goal: String?) {
        Log.i(TAG, "Triggering Level 2 Intervention")
        _interventionLevel.value = 2
        lastInterventionTime = System.currentTimeMillis()
        
        val mins = durationMs / 60000
        overlayManager.showFullScreenOverlay {
            IntentPopup(
                stats = "You've watched approximately $reelsCount reels in the last $mins minutes.",
                goal = goal,
                onSnooze = {
                    snoozeCount++
                    overlayManager.removeOverlay()
                    // lastInterventionTime is already set, so it will wait SNOOZE_DURATION_MS
                },
                onCloseApp = {
                    closeCurrentApp()
                }
            )
        }
    }

    private fun triggerLevel3() {
        Log.i(TAG, "Triggering Level 3 Intervention (Lock)")
        _interventionLevel.value = 3
        
        var remaining = COOLDOWN_DURATION_SEC
        
        cooldownJob?.cancel()
        cooldownJob = scope.launch {
            while (remaining > 0) {
                overlayManager.showFullScreenOverlay {
                    CooldownLock(
                        remainingSeconds = remaining,
                        onCloseApp = {
                            closeCurrentApp()
                        }
                    )
                }
                delay(1000)
                remaining--
            }
            // Cooldown finished
            overlayManager.removeOverlay()
            _interventionLevel.value = 0
            snoozeCount = 0
            lastInterventionTime = System.currentTimeMillis()
        }
    }

    private fun closeCurrentApp() {
        overlayManager.removeOverlay()
        val startMain = Intent(Intent.ACTION_MAIN)
        startMain.addCategory(Intent.CATEGORY_HOME)
        startMain.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(startMain)
    }
}
