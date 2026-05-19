package com.sagar.scrollaware.events

/**
 * Represents a behavioral event captured by the system.
 */
sealed class UsageEvent {
    data class AppSwitch(val packageName: String) : UsageEvent()
    data class Scroll(val packageName: String, val timestamp: Long = System.currentTimeMillis()) : UsageEvent()
}

/**
 * Interface for components that can process usage events.
 */
interface UsageEventProcessor {
    fun onEvent(event: UsageEvent)
}
