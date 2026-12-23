package com.example.domain

import com.example.model.SocialPlatform
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

enum class OnboardingAudience(val id: String) {
    MYSELF("myself"),
    KIDS("kids")
}

enum class AgeRange(val label: String, val midpointAge: Int) {
    TEEN_13_17("13–17", 15),
    YOUNG_18_22("18–22", 20),
    TWENTIES_23_29("23–29", 26),
    ADULT_30_PLUS("30+", 35);

    companion object {
        fun fromLabel(label: String): AgeRange =
            entries.firstOrNull { it.label == label } ?: YOUNG_18_22
    }
}

enum class FocusGoal(
    val id: String,
    val title: String,
    val subtitle: String,
    val weeklyCopy: String
) {
    SLEEP("sleep", "Sleep deeper", "Stop trading midnight hours for feeds", "better rest & calmer mornings"),
    FOCUS("focus", "Lock in daily", "Protect deep work, classes & projects", "uninterrupted focus blocks"),
    PRESENT("present", "Be present IRL", "Show up for people right in front of you", "real conversations & zero phubbing"),
    CREATE("create", "Build & create", "Spend more time making than consuming", "hobbies, art & personal wins");

    companion object {
        fun fromId(id: String): FocusGoal =
            entries.firstOrNull { it.id == id } ?: FOCUS
    }
}

enum class OnboardingTrigger(
    val id: String,
    val title: String,
    val subtitle: String,
    val platform: SocialPlatform? = null
) {
    IG_REELS(
        id = "ig_reels",
        title = "Instagram Reels",
        subtitle = "Open to check one story, lose 40 minutes",
        platform = SocialPlatform.INSTAGRAM
    ),
    SHARED_REELS(
        id = "shared_reels",
        title = "Reels friends send",
        subtitle = "Watch the link, get trapped in the next swipe",
        platform = SocialPlatform.INSTAGRAM
    ),
    YT_SHORTS(
        id = "yt_shorts",
        title = "YouTube Shorts",
        subtitle = "Came for a tutorial, stayed for vertical clips",
        platform = SocialPlatform.YOUTUBE
    ),
    SNAP_SPOTLIGHT(
        id = "snap_spotlight",
        title = "Snapchat Spotlight",
        subtitle = "Endless clips right next to close-friend chats",
        platform = SocialPlatform.SNAPCHAT
    ),
    SNAP_DISCOVER(
        id = "snap_discover",
        title = "Discover & Stories",
        subtitle = "Clickbait feeds designed to pull attention",
        platform = SocialPlatform.SNAPCHAT
    ),
    LATE_NIGHT_BED(
        id = "late_night_bed",
        title = "Late-night scrolling",
        subtitle = "One last scroll that pushes bedtime past 1 AM",
        platform = null
    )
}

data class OnboardingStats(
    val dailyScrollHours: Float,
    val dailyGoalMinutes: Int,
    val ageRange: AgeRange,
    val wakingPercentGone: Int,
    val remainingYears: Int,
    val lifetimeMinutesLost: Long,
    val lifetimeYearsLost: Float,
    val weeklyHoursReclaimed: Float,
    val daysBackPerYear: Int,
    val reductionPercent: Int,
    val livedLifeFraction: Float,
    val sleepLifeFraction: Float,
    val scrollLifeFraction: Float,
    val reclaimLifeFraction: Float
)

object OnboardingMetrics {
    private const val EXPECTED_LIFESPAN_YEARS = 80f
    private const val WAKING_HOURS_PER_DAY = 16f
    private const val SLEEP_HOURS_PER_DAY = 8f

    fun calculate(
        dailyScrollHours: Float,
        ageRange: AgeRange,
        dailyGoalMinutes: Int
    ): OnboardingStats {
        val safeHours = dailyScrollHours.coerceIn(0.5f, 10f)
        val safeGoalMins = dailyGoalMinutes.coerceIn(10, 240)
        val currentMinsPerDay = safeHours * 60f
        val remainingYears = (EXPECTED_LIFESPAN_YEARS - ageRange.midpointAge).roundToInt().coerceAtLeast(10)

        val wakingPct = ((safeHours / WAKING_HOURS_PER_DAY) * 100f).roundToInt().coerceIn(1, 99)
        val lifetimeMins = (currentMinsPerDay * 365f * remainingYears).roundToInt().toLong()
        val lifetimeYears = (safeHours / 24f) * remainingYears

        val savedMinsPerDay = (currentMinsPerDay - safeGoalMins).coerceAtLeast(0f)
        val weeklyHoursReclaimed = (savedMinsPerDay * 7f) / 60f
        val daysBackPerYear = ((savedMinsPerDay * 365f) / 1440f).roundToInt()
        val reductionPct = if (currentMinsPerDay > 0f) {
            ((savedMinsPerDay / currentMinsPerDay) * 100f).roundToInt().coerceIn(0, 95)
        } else {
            0
        }

        // Honest life-in-weeks grid proportions summing to <= 1.0f
        val livedFrac = (ageRange.midpointAge / EXPECTED_LIFESPAN_YEARS).coerceIn(0.05f, 0.85f)
        val remainingFrac = (1f - livedFrac).coerceAtLeast(0.05f)
        val sleepFrac = remainingFrac * (SLEEP_HOURS_PER_DAY / 24f)
        val rawScrollFrac = remainingFrac * (safeHours / 24f)
        val rawReclaimFrac = remainingFrac * (savedMinsPerDay / 1440f)
        val scrollKeepFrac = (rawScrollFrac - rawReclaimFrac).coerceAtLeast(0f)
        val scrollTotalFrac = (scrollKeepFrac + rawReclaimFrac).coerceAtMost(remainingFrac - sleepFrac)

        return OnboardingStats(
            dailyScrollHours = safeHours,
            dailyGoalMinutes = safeGoalMins,
            ageRange = ageRange,
            wakingPercentGone = wakingPct,
            remainingYears = remainingYears,
            lifetimeMinutesLost = lifetimeMins,
            lifetimeYearsLost = lifetimeYears,
            weeklyHoursReclaimed = weeklyHoursReclaimed,
            daysBackPerYear = daysBackPerYear,
            reductionPercent = reductionPct,
            livedLifeFraction = livedFrac,
            sleepLifeFraction = sleepFrac,
            scrollLifeFraction = (scrollTotalFrac - rawReclaimFrac).coerceAtLeast(0.01f),
            reclaimLifeFraction = rawReclaimFrac.coerceAtMost(scrollTotalFrac).coerceAtLeast(0f)
        )
    }

    fun formatHours(hours: Float): String {
        return if (hours % 1f < 0.05f || hours % 1f > 0.95f) {
            "${hours.roundToInt()}h"
        } else {
            String.format(Locale.US, "%.1fh", hours)
        }
    }

    fun formatYears(years: Float): String = String.format(Locale.US, "%.1f", years)

    fun formatWeeklyHours(hours: Float): String =
        if (hours >= 10f) String.format(Locale.US, "%.0f", hours)
        else String.format(Locale.US, "%.1f", hours)

    fun formatMinutesWithCommas(minutes: Long): String =
        NumberFormat.getNumberInstance(Locale.US).format(minutes)

    fun scrollMoodLabel(hours: Float): String = when {
        hours < 1.5f -> "Intentional already — easy to keep clean."
        hours < 3.0f -> "Quietly borrowing a few evenings each week."
        hours < 4.5f -> "Close to a part-time job spent in feeds."
        hours < 6.0f -> "Heavy loop — huge clarity once trimmed."
        else -> "High pull. Cutting back changes your whole day."
    }

    fun weeksLostAhead(stats: OnboardingStats): Int =
        (stats.lifetimeYearsLost * 52f).roundToInt().coerceAtLeast(1)

    fun weeksLived(ageRange: AgeRange): Int =
        ageRange.midpointAge * 52

    fun totalLifeWeeks(): Int = 80 * 52
}
