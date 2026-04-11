package com.stresssense.app.utils

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Calendar
import kotlin.math.max

data class AppUsageStat(
    val packageName: String,
    val foregroundTimeMs: Long,
)

data class UsageSleepReport(
    val totalScreenTimeHours: Double,
    val appUsageStats: List<AppUsageStat>,
    val estimatedSleepHours: Double,
    val longestNightInactivityMinutes: Long,
    val nightScreenOffMinutes: Long,
)

data class UsageFeatures(
    val screenTimeHours: Double,
    val appSwitches: Int,
    val socialMediaRatio: Double,
    val topApps: List<Map<String, String>>,
    val categoryShares: List<UsageCategoryShare>,
    val lateNightUsage: Boolean,
)

data class UsageCategoryShare(
    val category: String,
    val percentage: Double,
    val minutes: Long,
)

object UsageStatsHelper {
    private val socialKeywords = listOf(
        "instagram", "facebook", "whatsapp", "snapchat", "twitter", "x", "reddit", "telegram", "youtube", "discord"
    )
    private val productivityKeywords = listOf("docs", "drive", "notion", "slack", "teams", "zoom", "meet", "calendar", "office", "sheets")
    private val entertainmentKeywords = listOf("netflix", "primevideo", "hotstar", "spotify", "music", "mxplayer", "jio", "sonyliv")
    private val gamingKeywords = listOf("game", "pubg", "bgmi", "freefire", "clash", "candycrush", "roblox")
    private val communicationKeywords = listOf("gmail", "mail", "messages", "phone", "call", "dialer")

    fun hasUsageStatsPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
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
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun requestUsageStatsPermission(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun getTodayScreenTimeHours(context: Context): Float {
        if (!hasUsageStatsPermission(context)) return 0f
        return getDailyUsageAndSleepReport(context).totalScreenTimeHours.toFloat()
    }

    fun getDailyUsageAndSleepReport(context: Context): UsageSleepReport {
        if (!hasUsageStatsPermission(context)) {
            return UsageSleepReport(
                totalScreenTimeHours = 0.0,
                appUsageStats = emptyList(),
                estimatedSleepHours = 0.0,
                longestNightInactivityMinutes = 0L,
                nightScreenOffMinutes = 0L,
            )
        }

        return try {
            val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val endTime = System.currentTimeMillis()
            val startTime = getStartOfTodayMillis()

            val appUsageByPackage = collectForegroundUsageByAppFromEvents(usageStatsManager, startTime, endTime)
            val appUsageStats = appUsageByPackage.entries
                .filter { (pkg, durationMs) -> pkg.isNotBlank() && durationMs > 0L }
                .map { (pkg, durationMs) ->
                    AppUsageStat(
                        packageName = pkg,
                        foregroundTimeMs = durationMs,
                    )
                }
                .sortedByDescending { it.foregroundTimeMs }

            val totalForegroundMs = appUsageStats.sumOf { it.foregroundTimeMs }

            val (nightStart, nightEnd) = getNightWindowBounds()
            val longestInactivityMs = estimateLongestNightInactivity(usageStatsManager, nightStart, nightEnd)
            val screenOffMs = estimateNightScreenOffDuration(usageStatsManager, nightStart, nightEnd)

            val inactivityHours = longestInactivityMs / (1000.0 * 60.0 * 60.0)
            val screenOffHours = screenOffMs / (1000.0 * 60.0 * 60.0)
            val estimatedSleepHours = if (inactivityHours >= 1.0) {
                max(inactivityHours, screenOffHours).coerceIn(0.0, 12.0)
            } else {
                0.0
            }

            UsageSleepReport(
                totalScreenTimeHours = totalForegroundMs / (1000.0 * 60.0 * 60.0),
                appUsageStats = appUsageStats,
                estimatedSleepHours = estimatedSleepHours,
                longestNightInactivityMinutes = longestInactivityMs / (1000L * 60L),
                nightScreenOffMinutes = screenOffMs / (1000L * 60L),
            )
        } catch (_: Exception) {
            UsageSleepReport(
                totalScreenTimeHours = 0.0,
                appUsageStats = emptyList(),
                estimatedSleepHours = 0.0,
                longestNightInactivityMinutes = 0L,
                nightScreenOffMinutes = 0L,
            )
        }
    }

    fun getDailyUsageFeatures(context: Context): UsageFeatures {
        if (!hasUsageStatsPermission(context)) {
            return UsageFeatures(
                screenTimeHours = 0.0,
                appSwitches = 0,
                socialMediaRatio = 0.0,
                topApps = emptyList(),
                categoryShares = emptyList(),
                lateNightUsage = false,
            )
        }

        val report = getDailyUsageAndSleepReport(context)
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = System.currentTimeMillis()
        val startTime = getStartOfTodayMillis()

        val nonSystemEntries = report.appUsageStats
            .filter { stat -> !stat.packageName.startsWith("com.android") && stat.foregroundTimeMs > 0L }

        val totalForegroundMs = nonSystemEntries.sumOf { it.foregroundTimeMs }
        val socialForegroundMs = nonSystemEntries
            .filter { stat -> isSocialMediaPackage(stat.packageName) }
            .sumOf { it.foregroundTimeMs }

        val topApps = nonSystemEntries
            .sortedByDescending { it.foregroundTimeMs }
            .take(5)
            .map { stat ->
                val minutes = stat.foregroundTimeMs / (1000L * 60L)
                mapOf(
                    "package" to stat.packageName,
                    "minutes" to minutes.toString(),
                )
            }

        val appSwitches = estimateAppSwitches(usageStatsManager, startTime, endTime)
        val lateNightUsage = hasLateNightUsage(usageStatsManager)

        val categoryMs = mutableMapOf<String, Long>()
        nonSystemEntries.forEach { stat ->
            val category = classifyAppCategory(stat.packageName)
            categoryMs[category] = (categoryMs[category] ?: 0L) + stat.foregroundTimeMs
        }
        val categoryShares = if (totalForegroundMs > 0L) {
            categoryMs.entries
                .map { (category, durationMs) ->
                    UsageCategoryShare(
                        category = category,
                        percentage = (durationMs.toDouble() * 100.0) / totalForegroundMs.toDouble(),
                        minutes = durationMs / (1000L * 60L),
                    )
                }
                .sortedByDescending { it.percentage }
        } else {
            emptyList()
        }

        return UsageFeatures(
            screenTimeHours = report.totalScreenTimeHours,
            appSwitches = appSwitches,
            socialMediaRatio = if (totalForegroundMs > 0) socialForegroundMs.toDouble() / totalForegroundMs else 0.0,
            topApps = if (topApps.isNotEmpty()) topApps else report.appUsageStats.take(5).map { app ->
                mapOf(
                    "package" to app.packageName,
                    "minutes" to (app.foregroundTimeMs / (1000L * 60L)).toString(),
                )
            },
            categoryShares = categoryShares,
            lateNightUsage = lateNightUsage,
        )
    }

    private fun getNightWindowBounds(): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val today = LocalDate.now(zone)

        val nightStartDate = if (now.toLocalTime().isBefore(LocalTime.of(10, 0))) today.minusDays(1) else today
        val nightStart = nightStartDate.atTime(22, 0).atZone(zone).toInstant().toEpochMilli()
        val nightEnd = nightStartDate.plusDays(1).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        return nightStart to nightEnd
    }

    private fun getStartOfTodayMillis(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    private fun collectForegroundUsageByAppFromEvents(
        usageStatsManager: UsageStatsManager,
        startTime: Long,
        endTime: Long,
    ): Map<String, Long> {
        val usageEvents = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()
        val appStartTimes = mutableMapOf<String, Long>()
        val appDurations = mutableMapOf<String, Long>()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val pkg = event.packageName ?: continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    appStartTimes[pkg] = event.timeStamp
                }

                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    val startedAt = appStartTimes.remove(pkg) ?: continue
                    if (event.timeStamp > startedAt) {
                        appDurations[pkg] = (appDurations[pkg] ?: 0L) + (event.timeStamp - startedAt)
                    }
                }
            }
        }

        appStartTimes.forEach { (pkg, startedAt) ->
            if (endTime > startedAt) {
                appDurations[pkg] = (appDurations[pkg] ?: 0L) + (endTime - startedAt)
            }
        }

        return appDurations
    }

    private fun estimateLongestNightInactivity(
        usageStatsManager: UsageStatsManager,
        startTime: Long,
        endTime: Long,
    ): Long {
        val usageEvents = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()
        val foregroundEvents = mutableListOf<Long>()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED || event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                foregroundEvents.add(event.timeStamp)
            }
        }

        val points = mutableListOf(startTime)
        points.addAll(foregroundEvents.sorted())
        points.add(endTime)

        var longestGap = 0L
        for (i in 0 until points.lastIndex) {
            val gap = points[i + 1] - points[i]
            if (gap >= 60L * 60L * 1000L) {
                longestGap = max(longestGap, gap)
            }
        }
        return longestGap
    }

    private fun estimateNightScreenOffDuration(
        usageStatsManager: UsageStatsManager,
        startTime: Long,
        endTime: Long,
    ): Long {
        val usageEvents = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()
        var totalScreenOffMs = 0L
        var lastScreenOffAt: Long? = null

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            when (event.eventType) {
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> lastScreenOffAt = event.timeStamp
                UsageEvents.Event.SCREEN_INTERACTIVE -> {
                    val offAt = lastScreenOffAt
                    if (offAt != null && event.timeStamp > offAt) {
                        totalScreenOffMs += (event.timeStamp - offAt)
                        lastScreenOffAt = null
                    }
                }
            }
        }

        lastScreenOffAt?.let { offAt ->
            if (endTime > offAt) {
                totalScreenOffMs += (endTime - offAt)
            }
        }

        return totalScreenOffMs
    }

    private fun estimateAppSwitches(usageStatsManager: UsageStatsManager, startTime: Long, endTime: Long): Int {
        val usageEvents = usageStatsManager.queryEvents(startTime, endTime)
        var switches = 0
        val event = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED || event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                switches++
            }
        }

        return (switches - 1).coerceAtLeast(0)
    }

    private fun hasLateNightUsage(usageStatsManager: UsageStatsManager): Boolean {
        val now = System.currentTimeMillis()
        val dayAgo = now - 1000L * 60L * 60L * 24L
        val usageEvents = usageStatsManager.queryEvents(dayAgo, now)
        val event = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            if (event.eventType != UsageEvents.Event.ACTIVITY_RESUMED && event.eventType != UsageEvents.Event.MOVE_TO_FOREGROUND) continue

            val hour = java.util.Calendar.getInstance().apply { timeInMillis = event.timeStamp }
                .get(java.util.Calendar.HOUR_OF_DAY)
            if (hour in 0..4) {
                return true
            }
        }

        return false
    }

    private fun isSocialMediaPackage(packageName: String): Boolean {
        val normalized = packageName.lowercase()
        return socialKeywords.any { keyword -> normalized.contains(keyword) }
    }

    private fun classifyAppCategory(packageName: String): String {
        val normalized = packageName.lowercase()
        return when {
            socialKeywords.any { normalized.contains(it) } -> "Social Media"
            productivityKeywords.any { normalized.contains(it) } -> "Productivity"
            entertainmentKeywords.any { normalized.contains(it) } -> "Entertainment"
            gamingKeywords.any { normalized.contains(it) } -> "Gaming"
            communicationKeywords.any { normalized.contains(it) } -> "Communication"
            else -> "Other"
        }
    }
}
