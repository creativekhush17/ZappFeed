package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.SleepEvaluator
import com.example.model.SocialPlatform
import com.example.ui.DayUsageSummary
import com.example.ui.FocusUiState
import com.example.ui.components.NeoStickerCard
import com.example.ui.components.PlatformBadgeIcon
import com.example.ui.components.StickerTagPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.components.platformPopPalette
import com.example.ui.theme.AcidVolt
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.HyperCobaltDeep
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MintSoda
import com.example.ui.theme.OledBorder
import com.example.ui.theme.PopCoral
import com.example.ui.theme.PureWhite

/**
 * Offline Club — Wrapped-Style Flex & Screen Time Insights.
 * Bold asymmetric bento cards, neo-pop chunky weekly bars, and pop-colored leaderboard meters.
 */
@Composable
fun ScreenTimeScreen(
    uiState: FocusUiState,
    onSelectDay: (Int) -> Unit,
    onOpenPlatform: (SocialPlatform) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showScoreInfo by remember { mutableStateOf(false) }
    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateTrigger = true }

    val targetRingFraction = if (animateTrigger) uiState.lockedInScorePercent / 100f else 0f
    val ringSweep by animateFloatAsState(
        targetValue = targetRingFraction,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "focusRingSweep"
    )

    val dark = isDarkSurfaceTheme()
    val summaries = uiState.sevenDaySummaries
    val selectedDay: DayUsageSummary? = summaries.getOrNull(uiState.selectedStatsDayIndex)
    val selectedDaySeconds = selectedDay?.totalSeconds ?: uiState.todayTotalSeconds
    val selectedDayLabel = if (uiState.selectedStatsDayIndex == 6) {
        "Today's Breakdown"
    } else {
        "${selectedDay?.slot?.fullDayLabel ?: "Selected day"} Breakdown"
    }
    val totalFilteredToday =
        uiState.todayAdsBlocked + uiState.todaySuggestedBlocked + uiState.todayShortFormBlocked

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .widthIn(max = 600.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Insights",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    StickerTagPill(
                        text = "7-DAY",
                        backgroundColor = PopCoral,
                        contentColor = PureWhite
                    )
                }
                Text(
                    text = "Local usage & blocked distractions",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { showScoreInfo = true },
                modifier = Modifier.testTag("locked_in_info_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "How Locked In score is calculated",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Asymmetric Wrapped-Style Bento Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Hyper-Cobalt Locked-In Score Ring Card
            NeoStickerCard(
                containerColor = HyperCobalt,
                borderColor = if (dark) AcidVolt.copy(alpha = 0.5f) else InkBlack,
                shadowColor = if (dark) AcidVolt.copy(alpha = 0.35f) else InkBlack,
                cornerRadius = 26.dp,
                shadowOffset = 4.dp,
                borderWidth = 1.8.dp,
                modifier = Modifier
                    .weight(1.08f)
                    .height(194.dp)
                    .testTag("locked_in_ring")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(HyperCobalt, HyperCobaltDeep),
                                start = Offset(0f, 0f),
                                end = Offset(400f, 460f)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "LOCKED-IN SCORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AcidVolt
                        )
                        Box(
                            modifier = Modifier.size(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 11.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                drawArc(
                                    color = PureWhite.copy(alpha = 0.16f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = AcidVolt,
                                    startAngle = -90f,
                                    sweepAngle = 360f * ringSweep,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "${uiState.lockedInScorePercent}%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite
                            )
                        }
                        Text(
                            text = "goal ${uiState.preferences.dailyGoalMinutes}m / day",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Right: Stacked Pop Cards
            Column(
                modifier = Modifier
                    .weight(0.92f)
                    .height(194.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeoStickerCard(
                    containerColor = MaterialTheme.colorScheme.surface,
                    cornerRadius = 22.dp,
                    shadowOffset = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.HourglassEmpty,
                                contentDescription = null,
                                tint = HyperCobalt,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "TODAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = SleepEvaluator.formatDurationShort(uiState.todayTotalSeconds),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                NeoStickerCard(
                    containerColor = AcidVolt,
                    borderColor = InkBlack,
                    cornerRadius = 22.dp,
                    shadowOffset = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = InkBlack,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "ZAPPED",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkBlack.copy(alpha = 0.72f)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$totalFilteredToday",
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkBlack
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 7-Day Chunky Neo-Pop Bar Chart Card
        NeoStickerCard(
            containerColor = MaterialTheme.colorScheme.surface,
            cornerRadius = 26.dp,
            shadowOffset = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BarChart,
                            contentDescription = null,
                            tint = HyperCobalt,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Weekly Vibe",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    StickerTagPill(
                        text = "TAP BAR",
                        backgroundColor = MintSoda,
                        contentColor = InkBlack
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SevenDayBarChart(
                    summaries = summaries,
                    selectedIndex = uiState.selectedStatsDayIndex,
                    onSelectDay = onSelectDay
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Selected Day Platform Leaderboard Card
        NeoStickerCard(
            containerColor = MaterialTheme.colorScheme.surface,
            cornerRadius = 26.dp,
            shadowOffset = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedDayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val blockedCount = selectedDay?.totalBlocked ?: 0
                    StickerTagPill(
                        text = "$blockedCount ZAPPED",
                        backgroundColor = AcidVolt,
                        contentColor = InkBlack
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = SleepEvaluator.formatDurationShort(selectedDaySeconds),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("stats_selected_total")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "clean time",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                val perPlatform = selectedDay?.perPlatformSeconds
                    ?: SocialPlatform.entries.associateWith { 0L }
                val sortedPlatforms = SocialPlatform.entries.sortedByDescending { perPlatform[it] ?: 0L }
                val maxPlatformSeconds = (perPlatform.values.maxOrNull() ?: 0L).coerceAtLeast(60L)

                if (selectedDaySeconds == 0L) {
                    Text(
                        text = "Quiet day so far — launch any app from Feed to start tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    sortedPlatforms.forEach { platform ->
                        val secs = perPlatform[platform] ?: 0L
                        val fraction = if (secs == 0L) 0.05f
                        else (secs.toFloat() / maxPlatformSeconds.toFloat()).coerceIn(0.08f, 1f)

                        PlatformUsageRow(
                            platform = platform,
                            secondsSpent = secs,
                            dailyLimitMinutes = uiState.ruleFor(platform).dailyLimitMinutes,
                            progressFraction = fraction,
                            onClick = { onOpenPlatform(platform) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(104.dp))
    }

    if (showScoreInfo) {
        AlertDialog(
            onDismissRequest = { showScoreInfo = false },
            title = { Text("Locked-In Score", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Shows how much of your daily ${uiState.preferences.dailyGoalMinutes}-minute social budget you saved today. Blocking Reels, Shorts, and Spotlight keeps it maxed out.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showScoreInfo = false }) { Text("Got it") }
            }
        )
    }
}

@Composable
private fun SevenDayBarChart(
    summaries: List<DayUsageSummary>,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit
) {
    if (summaries.isEmpty()) return
    val maxSeconds = summaries.maxOf { it.totalSeconds }.coerceAtLeast(300L)
    val dark = isDarkSurfaceTheme()
    val borderColor = if (dark) OledBorder else InkBlack

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        summaries.forEachIndexed { index, summary ->
            val isSelected = index == selectedIndex
            val rawRatio = (summary.totalSeconds.toFloat() / maxSeconds.toFloat()).coerceIn(0f, 1f)
            val barFraction = if (summary.totalSeconds == 0L) 0.10f else (0.18f + rawRatio * 0.82f)
            val animatedFraction by animateFloatAsState(
                targetValue = barFraction,
                animationSpec = tween(durationMillis = 520),
                label = "bar_$index"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectDay(index) }
                    .padding(vertical = 4.dp)
                    .testTag("stats_day_bar_$index"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = if (summary.totalSeconds > 0L) {
                        SleepEvaluator.formatDurationShort(summary.totalSeconds)
                    } else {
                        "0m"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .fillMaxHeight(animatedFraction)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                when {
                                    isSelected -> AcidVolt
                                    summary.totalSeconds == 0L -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    else -> HyperCobalt.copy(alpha = 0.72f)
                                }
                            )
                            .border(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                color = if (isSelected) InkBlack else borderColor.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp)
                            )
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) InkBlack
                            else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .border(
                            width = if (isSelected) 1.2.dp else 0.dp,
                            color = if (isSelected) AcidVolt else Color.Transparent,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = summary.slot.shortDayLetter,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isSelected) AcidVolt
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PlatformUsageRow(
    platform: SocialPlatform,
    secondsSpent: Long,
    dailyLimitMinutes: Int,
    progressFraction: Float,
    onClick: () -> Unit
) {
    val palette = platformPopPalette(platform)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlatformBadgeIcon(platform = platform, size = 38.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = platform.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${SleepEvaluator.formatDurationShort(secondsSpent)} / ${dailyLimitMinutes}m",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.2.dp, InkBlack, CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            if (secondsSpent > 0L) palette.accentColor
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                )
            }
        }
    }
}
