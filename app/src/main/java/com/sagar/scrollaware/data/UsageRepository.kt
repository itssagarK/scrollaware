package com.sagar.scrollaware.data

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import java.util.Calendar

/**
 * Repository responsible for fetching app usage statistics from the system.
 */
class UsageRepository(private val context: Context) {

    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private val packageManager = context.packageManager

    /**
     * Fetches the top [limit] most used apps in the last 24 hours.
     */
    fun getTopApps(limit: Int = 10): List<AppUsage> {
        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startTime = calendar.timeInMillis

        // Query usage stats since the start of the day
        val usageStats = usageStatsManager.queryAndAggregateUsageStats(startTime, endTime)

        return usageStats.values
            .filter { it.totalTimeInForeground > 0 }
            .map { stats ->
                val packageName = stats.packageName
                val appName = try {
                    val appInfo = packageManager.getApplicationInfo(packageName, 0)
                    packageManager.getApplicationLabel(appInfo).toString()
                } catch (e: PackageManager.NameNotFoundException) {
                    packageName
                }
                
                val icon = try {
                    packageManager.getApplicationIcon(packageName)
                } catch (e: PackageManager.NameNotFoundException) {
                    null
                }

                AppUsage(
                    packageName = packageName,
                    appName = appName,
                    usageTime = stats.totalTimeInForeground,
                    icon = icon
                )
            }
            .filter { it.appName != context.packageName && it.packageName != "com.android.launcher" } // Filter out self and launcher for better UX
            .sortedByDescending { it.usageTime }
            .take(limit)
    }

    /**
     * Calculates the total usage time for all apps since the start of the day.
     */
    fun getTotalUsageTime(): Long {
        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startTime = calendar.timeInMillis

        val usageStats = usageStatsManager.queryAndAggregateUsageStats(startTime, endTime)
        return usageStats.values.sumOf { it.totalTimeInForeground }
    }
}
