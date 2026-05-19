package com.sagar.scrollaware.data.local.dao

import androidx.room.*
import com.sagar.scrollaware.data.local.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageDao {
    
    // Reel Sessions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReelSession(session: ReelSessionEntity)

    @Query("SELECT * FROM reel_sessions WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis ORDER BY startTime DESC")
    fun getReelSessionsInRange(startMillis: Long, endMillis: Long): Flow<List<ReelSessionEntity>>

    @Query("SELECT SUM(estimatedReelsCount) FROM reel_sessions WHERE dateMillis >= :startMillis")
    fun getTotalReelsCountSince(startMillis: Long): Flow<Int?>

    @Query("SELECT SUM(estimatedReelsCount) FROM reel_sessions WHERE dateMillis >= :startMillis")
    fun getTotalReelsCountSinceSync(startMillis: Long): Int?

    @Query("SELECT * FROM reel_sessions WHERE dateMillis >= :startMillis")
    suspend fun getReelSessionsSince(startMillis: Long): List<ReelSessionEntity>

    // Interventions
    @Insert
    suspend fun insertIntervention(intervention: InterventionEntity)

    @Query("SELECT COUNT(*) FROM interventions WHERE timestamp >= :startMillis")
    fun getInterventionCountSince(startMillis: Long): Flow<Int>

    @Query("SELECT * FROM interventions WHERE timestamp >= :startMillis")
    suspend fun getInterventionsSince(startMillis: Long): List<InterventionEntity>

    // Usage Stats
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateUsage(stats: UsageStatsEntity)

    @Query("SELECT * FROM usage_stats WHERE dateMillis = :dateMillis")
    fun getStatsForDate(dateMillis: Long): Flow<List<UsageStatsEntity>>
    
    @Query("SELECT SUM(totalTimeMs) FROM usage_stats WHERE dateMillis = :dateMillis")
    fun getTotalUsageForDate(dateMillis: Long): Flow<Long?>

    @Query("SELECT * FROM usage_stats WHERE dateMillis >= :startMillis")
    suspend fun getUsageStatsSince(startMillis: Long): List<UsageStatsEntity>

    // Reminders
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity)

    @Query("SELECT * FROM reminders")
    fun getAllReminders(): Flow<List<ReminderEntity>>

    @Delete
    suspend fun deleteReminder(reminder: ReminderEntity)

    // Goals
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity)

    @Query("SELECT * FROM user_goals WHERE id = 0")
    fun getGoal(): Flow<GoalEntity?>

    @Query("SELECT * FROM user_goals WHERE id = 0")
    suspend fun getGoalSync(): GoalEntity?
}
