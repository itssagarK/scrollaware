package com.sagar.scrollaware.tracking

import java.util.UUID

/**
 * Represents a single estimated reel/short-form video interaction.
 */
data class ReelEvent(
    val id: String = UUID.randomUUID().toString(),
    val packageName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val durationMs: Long = 0L // Estimated time spent on this specific reel
)

/**
 * Represents a continuous session of watching short-form content.
 */
data class ReelSession(
    val id: String = UUID.randomUUID().toString(),
    val packageName: String,
    val startTime: Long = System.currentTimeMillis(),
    var endTime: Long? = null,
    var estimatedReelsCount: Int = 0,
    val events: MutableList<ReelEvent> = mutableListOf()
) {
    val durationMs: Long
        get() = (endTime ?: System.currentTimeMillis()) - startTime
    
    val reelsPerMinute: Float
        get() {
            val minutes = durationMs / 60000f
            return if (minutes > 0) estimatedReelsCount / minutes else 0f
        }
}
