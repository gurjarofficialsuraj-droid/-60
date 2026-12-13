package com.example.system

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.time.LocalDate
import java.time.ZoneId

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val minutesUsed: Int
)

data class DeviceScreenTimeReport(
    val hasUsagePermission: Boolean,
    val todayTotalMinutes: Int,
    val yesterdayTotalMinutes: Int,
    val topApps: List<AppUsageEntry>
)

object ScreenTimeManager {

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    /**
     * Reads real device app usage when permission is granted.
     * Never fabricates or pretends to track other apps if permission is denied.
     */
    fun readDeviceUsageReport(context: Context): DeviceScreenTimeReport {
        if (!hasUsageStatsPermission(context)) {
            return DeviceScreenTimeReport(
                hasUsagePermission = false,
                todayTotalMinutes = 0,
                yesterdayTotalMinutes = 0,
                topApps = emptyList()
            )
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return DeviceScreenTimeReport(true, 0, 0, emptyList())

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMillis = System.currentTimeMillis()
        val yesterdayStart = today.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val todayStats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, todayStart, nowMillis)
            .orEmpty()
            .filter { it.totalTimeInForeground > 60_000L }

        val yesterdayStats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, yesterdayStart, todayStart)
            .orEmpty()
            .filter { it.totalTimeInForeground > 60_000L }

        val pm = context.packageManager
        val mergedToday = mutableMapOf<String, Long>()
        for (stat in todayStats) {
            mergedToday[stat.packageName] = (mergedToday[stat.packageName] ?: 0L) + stat.totalTimeInForeground
        }

        val appEntries = mergedToday.entries
            .map { (pkg, ms) ->
                val label = resolveAppLabel(pm, pkg)
                AppUsageEntry(
                    packageName = pkg,
                    appName = label,
                    minutesUsed = (ms / 60_000L).toInt()
                )
            }
            .filter { it.minutesUsed > 0 }
            .sortedByDescending { it.minutesUsed }
            .take(10)

        val todayTotalMins = (mergedToday.values.sum() / 60_000L).toInt()
        val yesterdayTotalMins = (yesterdayStats.sumOf { it.totalTimeInForeground } / 60_000L).toInt()

        return DeviceScreenTimeReport(
            hasUsagePermission = true,
            todayTotalMinutes = todayTotalMins,
            yesterdayTotalMinutes = yesterdayTotalMins,
            topApps = appEntries
        )
    }

    private fun resolveAppLabel(pm: PackageManager, packageName: String): String {
        return try {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.')
        }
    }
}
