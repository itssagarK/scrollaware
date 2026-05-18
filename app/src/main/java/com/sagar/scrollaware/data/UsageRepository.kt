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
    fun getTopApps(limit: Int = 5): List<AppUsage> {
        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val startTime = calendar.timeInMillis

        // Query usage stats for the last 24 hours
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
            .sortedByDescending { it.usageTime }
            .take(limit)
    }
}
