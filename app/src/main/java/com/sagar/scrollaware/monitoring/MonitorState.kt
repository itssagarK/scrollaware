package com.sagar.scrollaware.monitoring

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A simple singleton to track the state of the monitor service.
 * This allows the UI to react to service changes easily.
 */
object MonitorState {
    // Targeted addictive apps
    val TARGET_PACKAGES = setOf(
        "com.instagram.android",
        "com.google.android.youtube",
        "com.zhiliaoapp.musically", // TikTok
        "com.facebook.katana"
    )

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning = _isServiceRunning.asStateFlow()

    private val _currentApp = MutableStateFlow<String?>(null)
    val currentApp = _currentApp.asStateFlow()

    fun setRunning(running: Boolean) {
        _isServiceRunning.value = running
        if (!running) _currentApp.value = null
    }

    fun setCurrentApp(packageName: String?) {
        _currentApp.value = packageName
    }
}
