package com.sagar.scrollaware.tracking

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Heuristic-based engine to detect short-form video consumption (Reels/Shorts/TikToks).
 */
class ReelDetectionEngine(private val onSessionFinalized: (ReelSession) -> Unit) {

    companion object {
        private const val TAG = "ReelDetectionEngine"
        private const val SESSION_TIMEOUT_MS = 30000L 
        private const val MIN_REEL_DURATION_MS = 2000L 
    }

    private var currentSession: ReelSession? = null
    private var lastScrollTime: Long = 0L

    private val _activeSession = MutableStateFlow<ReelSession?>(null)
    val activeSession = _activeSession.asStateFlow()

    fun onScrollDetected(packageName: String) {
        val currentTime = System.currentTimeMillis()
        
        if (currentSession == null || 
            currentSession?.packageName != packageName || 
            (currentTime - lastScrollTime > SESSION_TIMEOUT_MS)) {
            
            startNewSession(packageName, currentTime)
        }

        if (currentTime - lastScrollTime > MIN_REEL_DURATION_MS) {
            recordReelTransition(packageName, currentTime)
        }

        lastScrollTime = currentTime
    }

    private fun startNewSession(packageName: String, timestamp: Long) {
        currentSession?.let {
            it.endTime = lastScrollTime
            onSessionFinalized(it)
        }

        currentSession = ReelSession(packageName = packageName, startTime = timestamp)
        _activeSession.value = currentSession
    }

    private fun recordReelTransition(packageName: String, timestamp: Long) {
        val session = currentSession ?: return
        
        val duration = if (session.events.isEmpty()) {
            timestamp - session.startTime
        } else {
            timestamp - lastScrollTime
        }

        val event = ReelEvent(
            packageName = packageName,
            timestamp = timestamp,
            durationMs = duration
        )
        
        session.events.add(event)
        session.estimatedReelsCount++
        _activeSession.value = session.copy() 
    }

    fun onAppSwitch(packageName: String) {
        if (currentSession != null && currentSession?.packageName != packageName) {
            if (System.currentTimeMillis() - lastScrollTime > 5000) {
                finalizeSession()
            }
        }
    }

    private fun finalizeSession() {
        currentSession?.let {
            it.endTime = System.currentTimeMillis()
            onSessionFinalized(it)
        }
        currentSession = null
        _activeSession.value = null
    }
}
