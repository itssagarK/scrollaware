package com.sagar.scrollaware.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.sagar.scrollaware.data.local.dao.UsageDao
import com.sagar.scrollaware.data.local.entities.*
import com.sagar.scrollaware.tracking.ReelSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

/**
 * Repository that abstracts data access for analytics and usage tracking.
 */
class AnalyticsRepository(private val context: Context, private val usageDao: UsageDao) {

    /**
     * Data models for UI representation
     */
    data class AnalyticsSummary(
        val totalReels: Int,
        val totalSessions: Int,
        val addictionScore: Int,
        val focusScore: Int,
        val averageBingeDuration: Int, // in minutes
        val peakHour: Int,
        val topApp: String
    )

    /**
     * Goal-related methods
     */
    suspend fun setGoal(goalText: String, isFocusMode: Boolean) {
        usageDao.insertGoal(GoalEntity(goalText = goalText, isFocusModeEnabled = isFocusMode))
    }

    fun getGoal(): Flow<GoalEntity?> {
        return usageDao.getGoal()
    }

    suspend fun getGoalSync(): GoalEntity? {
        return usageDao.getGoalSync()
    }

    /**
     * Converts a domain ReelSession to a persistable entity and saves it.
     */
    suspend fun saveReelSession(session: ReelSession) {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = session.startTime
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        
        val entity = ReelSessionEntity(
            id = session.id,
            packageName = session.packageName,
            startTime = session.startTime,
            endTime = session.endTime ?: System.currentTimeMillis(),
            estimatedReelsCount = session.estimatedReelsCount,
            reelsPerMinute = session.reelsPerMinute,
            dateMillis = calendar.timeInMillis
        )
        usageDao.insertReelSession(entity)
    }

    /**
     * Gets the total estimated reels watched since the start of the current day.
     */
    fun getDailyReelsCount(): Flow<Int?> {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return usageDao.getTotalReelsCountSince(calendar.timeInMillis)
    }

    /**
     * Synchronous version of getDailyReelsCount for use in background loops.
     */
    fun getDailyReelsCountSync(): Int {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return usageDao.getTotalReelsCountSinceSync(calendar.timeInMillis) ?: 0
    }

    /**
     * Generates a comprehensive summary for a given time range (in days).
     */
    suspend fun getAnalyticsSummary(days: Int): AnalyticsSummary {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        val startTime = calendar.timeInMillis

        val sessions = usageDao.getReelSessionsSince(startTime)
        val interventions = usageDao.getInterventionsSince(startTime)
        val usage = usageDao.getUsageStatsSince(startTime)

        val totalReels = sessions.sumOf { it.estimatedReelsCount }
        val totalSessions = sessions.size
        
        // Calculate Addiction Score
        val addictionScore = calculateAddictionScore(sessions)
        
        // Calculate Focus Score (Inversely proportional to reels and interventions)
        val focusScore = calculateFocusScore(totalReels, interventions.size, days)

        // Calculate Average Binge Duration (Only sessions > 5 minutes)
        val bingeSessions = sessions.filter { (it.endTime - it.startTime) >= 5 * 60 * 1000L }
        val avgBinge = if (bingeSessions.isNotEmpty()) {
            bingeSessions.map { (it.endTime - it.startTime) / 60000 }.average().toInt()
        } else 0

        // Find Peak Hour
        val peakHour = sessions.groupBy { 
            val cal = Calendar.getInstance()
            cal.timeInMillis = it.startTime
            cal.get(Calendar.HOUR_OF_DAY)
        }.maxByOrNull { it.value.size }?.key ?: -1

        // Top Addictive App
        val packageManager = context.packageManager
        val topApp = sessions
            .filter { session ->
                val packageName = session.packageName
                val isSystemApp = try {
                    val info = packageManager.getApplicationInfo(packageName, 0)
                    (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                } catch (e: Exception) {
                    true // exclude if unknown
                }
                
                !isSystemApp && 
                packageName != "android" && 
                packageName != "com.android.systemui" && 
                packageName != "com.android.launcher"
            }
            .groupBy { it.packageName }
            .maxByOrNull { it.value.sumOf { s -> s.estimatedReelsCount } }
            .let { it?.key?.split(".")?.lastOrNull()?.replaceFirstChar { char -> char.uppercase() } ?: "None" }

        return AnalyticsSummary(
            totalReels = totalReels,
            totalSessions = totalSessions,
            addictionScore = addictionScore,
            focusScore = focusScore,
            averageBingeDuration = avgBinge,
            peakHour = peakHour,
            topApp = topApp
        )
    }

    private fun calculateAddictionScore(sessions: List<ReelSessionEntity>): Int {
        if (sessions.isEmpty()) return 0
        
        val totalReels = sessions.sumOf { it.estimatedReelsCount }
        val totalDurationMin = sessions.sumOf { (it.endTime - it.startTime) } / 60000f
        
        // Heuristic: Weight reels-per-minute and total duration
        val avgRPM = if (totalDurationMin > 0) totalReels / totalDurationMin else 0f
        
        val score = (avgRPM * 5 + totalDurationMin * 0.5f).coerceIn(0f, 100f)
        return score.toInt()
    }

    private fun calculateFocusScore(totalReels: Int, interventionCount: Int, days: Int): Int {
        val reelsPerDay = totalReels.toFloat() / days.coerceAtLeast(1)
        val score = (100 - (reelsPerDay * 0.5f) - (interventionCount * 2)).coerceIn(0f, 100f)
        return score.toInt()
    }

    /**
     * Reminders
     */
    fun getAllReminders(): Flow<List<ReminderEntity>> = usageDao.getAllReminders()

    suspend fun addReminder(hour: Int, minute: Int, label: String, days: String) {
        usageDao.insertReminder(ReminderEntity(hour = hour, minute = minute, label = label, daysOfWeek = days))
    }

    suspend fun deleteReminder(reminder: ReminderEntity) {
        usageDao.deleteReminder(reminder)
    }
}
