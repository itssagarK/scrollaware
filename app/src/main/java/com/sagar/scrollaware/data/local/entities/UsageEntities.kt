package com.sagar.scrollaware.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Persistable entity for a reel watching session.
 */
@Entity(
    tableName = "reel_sessions",
    indices = [Index(value = ["dateMillis"]), Index(value = ["packageName"])]
)
data class ReelSessionEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val startTime: Long,
    val endTime: Long,
    val estimatedReelsCount: Int,
    val reelsPerMinute: Float,
    val dateMillis: Long // For easier daily/weekly grouping
)

/**
 * Persistable entity for an intervention (e.g., a nudge shown to the user).
 */
@Entity(
    tableName = "interventions",
    indices = [Index(value = ["timestamp"])]
)
data class InterventionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val packageName: String,
    val timestamp: Long,
    val userAction: String // e.g., "Ignored", "Closed App"
)

/**
 * Persistable entity for daily usage summary.
 */
@Entity(
    tableName = "usage_stats",
    primaryKeys = ["dateMillis", "packageName"],
    indices = [Index(value = ["dateMillis"])]
)
data class UsageStatsEntity(
    val dateMillis: Long,
    val packageName: String,
    val totalTimeMs: Long,
    val lastUsedTimestamp: Long
)

/**
 * Persistable entity for user reminders/alarms.
 */
@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean = true,
    val daysOfWeek: String // e.g., "1,2,3,4,5" for weekdays
)

/**
 * Persistable entity for the user's focus goal.
 */
@Entity(tableName = "user_goals")
data class GoalEntity(
    @PrimaryKey val id: Int = 0, // Only one goal at a time for simplicity
    val goalText: String,
    val isFocusModeEnabled: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
