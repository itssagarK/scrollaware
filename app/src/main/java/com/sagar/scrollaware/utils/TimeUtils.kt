package com.sagar.scrollaware.utils

import java.util.concurrent.TimeUnit

/**
 * Utility functions for time formatting.
 */
object TimeUtils {
    /**
     * Formats milliseconds into a readable string (e.g., "2h 15m").
     */
    fun formatDuration(millis: Long): String {
        val hours = TimeUnit.MILLISECONDS.toHours(millis)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60
        
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }
}
