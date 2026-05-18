package com.sagar.scrollaware.data

import android.graphics.drawable.Drawable

/**
 * Data class representing the usage information of an application.
 *
 * @property packageName The unique package name of the app (e.g., "com.instagram.android").
 * @property appName The user-friendly name of the app (e.g., "Instagram").
 * @property usageTime Total time spent on the app in milliseconds.
 * @property icon The app's launcher icon.
 */
data class AppUsage(
    val packageName: String,
    val appName: String,
    val usageTime: Long,
    val icon: Drawable? = null
)
