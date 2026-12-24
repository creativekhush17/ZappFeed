package com.example.ui.screens.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.OnboardingMetrics
import com.example.domain.OnboardingStats
import com.example.domain.SleepEvaluator
import com.example.ui.components.FocusLiteMonogramBadge
import com.example.ui.components.NeoStickerCard
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.AcidVolt
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.HyperCobaltDeep
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MidnightIndigo
import com.example.ui.theme.MidnightIndigoMid
import com.example.ui.theme.MintSoda
import com.example.ui.theme.PopCoral
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Scroll-hours clock dial styled in the app's Neo-Pop Zine theme.
 */
@Composable
fun ScrollClockDial(hours: Float, modifier: Modifier = Modifier) {
    val dark = isDarkSurfaceTheme()
    val trackColor = if (dark) Color(0xFF28283B) else Color(0xFFEAE4D0)
    val sweepFraction = (hours / 10f).coerceIn(0.05f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = sweepFraction,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "scrollDialSweep"
    )
    val arcColor = when {
        hours >= 5f -> PopCoral
        hours >= 3f -> HyperCobalt
        else -> MintSoda
    }

    Box(modifier = modifier.size(196.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 17.dp.toPx()
            val inset = strokeWidth / 2f + 6.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val center = Offset(size.width / 2f, size.height / 2f)
            val outer = size.minDimension / 2f - 1.dp.toPx()
            val inner = outer - 5.dp.toPx()
            for (i in 0 until 24) {
                val angle = (i * 15.0 - 90.0) * PI / 180.0
                drawLine(
                    color = if (dark) Color.White.copy(alpha = 0.16f) else InkBlack.copy(alpha = 0.14f),
                    start = Offset(center.x + (inner * cos(angle)).toFloat(), center.y + (inner * sin(angle)).toFloat()),
                    end = Offset(center.x + (outer * cos(angle)).toFloat(), center.y + (outer * sin(angle)).toFloat()),
                    strokeWidth = if (i % 6 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawArc(trackColor, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Round))
            drawArc(arcColor, -90f, 360f * animatedSweep, false, Offset(inset, inset), arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = OnboardingMetrics.formatHours(hours),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "/ day",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Animated Life in Weeks grid styled in the app's original Neo-Pop Zine theme.
 */
@Composable
fun LifeInWeeksGrid(
    stats: OnboardingStats,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val dark = isDarkSurfaceTheme()
    val livedDot = if (dark) Color(0xFF4D4D66) else Color(0xFFB5AE9C)
    val openDot = if (dark) Color(0xFF232336) else Color(0xFFEDE7D5)
    val lostDot = PopCoral

    val cols = 26
    val rows = 20
    val totalDots = cols * rows
    val livedCount = (totalDots * stats.livedLifeFraction).roundToInt().coerceIn(1, totalDots - 1)
    val remainingCount = totalDots - livedCount
    val lostShareOfRemaining = (stats.dailyScrollHours / 24f).coerceIn(0.03f, 0.5f)
    val lostCount = (remainingCount * lostShareOfRemaining).roundToInt().coerceIn(1, remainingCount)

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(stats.ageRange, stats.dailyScrollHours) {
        revealed = false
        delay(60)
        revealed = true
    }
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(1100, easing = FastOutSlowInEasing),
        label = "weeksRevealPop"
    )
    val weeksLost = OnboardingMetrics.weeksLostAhead(stats)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        NeoStickerCard(
            containerColor = MaterialTheme.colorScheme.surface,
            borderColor = if (dark) Color(0xFF34344D) else InkBlack,
            shadowOffset = 4.dp,
            borderWidth = 1.6.dp,
            cornerRadius = 24.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(212.dp)
                ) {
                    val cellW = size.width / cols
                    val cellH = size.height / rows
                    val radius = (minOf(cellW, cellH) * 0.34f).coerceAtLeast(2.dp.toPx())
                    val lostStartIndex = totalDots - lostCount
                    val visibleDotCutoff = (totalDots * progress).roundToInt()

                    for (i in 0 until totalDots) {
                        val r = i / cols
                        val c = i % cols
                        val cx = c * cellW + cellW / 2f
                        val cy = r * cellH + cellH / 2f

                        val baseColor = when {
                            i < livedCount -> livedDot
                            i >= lostStartIndex -> lostDot
                            else -> openDot
                        }
                        val dotColor = if (i <= visibleDotCutoff) baseColor else openDot.copy(alpha = 0.35f)
                        drawCircle(color = dotColor, radius = radius, center = Offset(cx, cy))
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SimpleLegendItem(livedDot, strings.weeksLivedLabel)
                    SimpleLegendItem(openDot, strings.weeksRemainingLabel)
                    SimpleLegendItem(lostDot, strings.weeksScrollLabel)
                }
            }
        }

        NeoStickerCard(
            containerColor = HyperCobalt,
            borderColor = if (dark) AcidVolt.copy(alpha = 0.5f) else InkBlack,
            shadowColor = if (dark) AcidVolt.copy(alpha = 0.3f) else InkBlack,
            shadowOffset = 3.dp,
            borderWidth = 1.6.dp,
            cornerRadius = 20.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${strings.weeksCaptionPrefix} ${OnboardingMetrics.formatMinutesWithCommas(weeksLost.toLong())} ${strings.weeksCaptionSuffix}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = PureWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(HyperCobalt, HyperCobaltDeep)))
                    .padding(16.dp)
            )
        }
    }
}

/**
 * Reality Check styled cleanly in the app's original Neo-Pop Zine palette
 * (MidnightIndigo hero + single animated hairline + crisp 24h bar).
 */
@Composable
fun CalmCostBreakdownVisual(
    stats: OnboardingStats,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val dark = isDarkSurfaceTheme()
    val annualHoursTarget = (stats.dailyScrollHours * 365f).roundToInt()
    val annualDays = (annualHoursTarget / 24f).roundToInt()

    var start by remember { mutableStateOf(false) }
    LaunchedEffect(stats.dailyScrollHours, stats.ageRange) {
        start = false
        delay(60)
        start = true
    }

    val animatedHours by animateIntAsState(
        targetValue = if (start) annualHoursTarget else 0,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "annualHoursPop"
    )
    val barProgress by animateFloatAsState(
        targetValue = if (start) 1f else 0.04f,
        animationSpec = tween(820, easing = FastOutSlowInEasing),
        label = "dayBarPop"
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        NeoStickerCard(
            containerColor = MidnightIndigo,
            borderColor = if (dark) AcidVolt.copy(alpha = 0.55f) else InkBlack,
            shadowColor = if (dark) AcidVolt.copy(alpha = 0.35f) else InkBlack,
            shadowOffset = 4.dp,
            borderWidth = 1.6.dp,
            cornerRadius = 24.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(MidnightIndigo, MidnightIndigoMid)))
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.annualDrainLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = AcidVolt
                )
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = OnboardingMetrics.formatMinutesWithCommas(animatedHours.toLong()),
                        style = MaterialTheme.typography.displayLarge,
                        color = PureWhite
                    )
                    Text(
                        text = "hrs",
                        style = MaterialTheme.typography.titleLarge,
                        color = AcidVolt,
                        modifier = Modifier.padding(bottom = 7.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(((stats.wakingPercentGone / 100f) * barProgress).coerceIn(0.04f, 1f))
                            .clip(CircleShape)
                            .background(AcidVolt)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "About $annualDays full days gone every year — ${stats.wakingPercentGone}% of your waking hours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite.copy(alpha = 0.82f)
                )
            }
        }

        NeoStickerCard(
            containerColor = MaterialTheme.colorScheme.surface,
            borderColor = if (dark) Color(0xFF34344D) else InkBlack,
            shadowOffset = 3.dp,
            borderWidth = 1.4.dp,
            cornerRadius = 22.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.dayBreakdownLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = HyperCobalt
                )
                val sleepW = 8f / 24f
                val feedW = (stats.dailyScrollHours / 24f).coerceIn(0.03f, 0.48f)
                val youW = (1f - sleepW - feedW).coerceAtLeast(0.1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Box(Modifier.fillMaxHeight().weight((sleepW * barProgress).coerceAtLeast(0.01f)).background(HyperCobalt))
                    Box(Modifier.fillMaxHeight().weight((youW * barProgress).coerceAtLeast(0.01f)).background(MintSoda))
                    Box(Modifier.fillMaxHeight().weight((feedW * barProgress).coerceAtLeast(0.01f)).background(PopCoral))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SimpleLegendItem(HyperCobalt, "${strings.legendSleep} · 8h")
                    SimpleLegendItem(MintSoda, strings.legendYou)
                    SimpleLegendItem(PopCoral, "${strings.legendFeeds} · ${OnboardingMetrics.formatHours(stats.dailyScrollHours)}")
                }
            }
        }

        NeoStickerCard(
            containerColor = HyperCobalt,
            borderColor = InkBlack,
            shadowOffset = 3.dp,
            borderWidth = 1.4.dp,
            cornerRadius = 20.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(HyperCobalt, HyperCobaltDeep)))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = strings.ifNothingChanges,
                    style = MaterialTheme.typography.labelSmall,
                    color = AcidVolt
                )
                Text(
                    text = "${OnboardingMetrics.formatYears(stats.lifetimeYearsLost)} ${strings.yearsLostUnit}",
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite
                )
            }
        }
    }
}

@Composable
private fun SimpleLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Weekly Freedom Breakdown styled in the app's Neo-Pop Zine theme (zero icons).
 */
@Composable
fun MinimalWeeklyBreakdown(
    dailyScrollHours: Float,
    dailyGoalMinutes: Int,
    visible: Boolean,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val savedWeeklyHrs = ((dailyScrollHours * 60f - dailyGoalMinutes).coerceAtLeast(0f) * 7f / 60f)
    val workouts = (savedWeeklyHrs / 3.2f).roundToInt().coerceAtLeast(1)
    val focusHours = (savedWeeklyHrs * 0.45f).roundToInt().coerceAtLeast(1)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)) + expandVertically(tween(300)),
        modifier = modifier
    ) {
        NeoStickerCard(
            containerColor = HyperCobalt,
            borderColor = InkBlack,
            shadowOffset = 3.dp,
            borderWidth = 1.5.dp,
            cornerRadius = 22.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(HyperCobalt, HyperCobaltDeep)))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.weeklyFreedomTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = AcidVolt
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialStatCell(
                        value = "+${OnboardingMetrics.formatWeeklyHours(savedWeeklyHrs)}h",
                        label = "free / week",
                        accent = true,
                        modifier = Modifier.weight(1f)
                    )
                    EditorialStatCell(
                        value = "$workouts",
                        label = "workouts",
                        accent = false,
                        modifier = Modifier.weight(1f)
                    )
                    EditorialStatCell(
                        value = "${focusHours}h",
                        label = "deep focus",
                        accent = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialStatCell(
    value: String,
    label: String,
    accent: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = if (accent) AcidVolt else PureWhite
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite.copy(alpha = 0.78f)
        )
    }
}

@Composable
fun MinimalHabitCurveCanvas(
    dailyScrollHours: Float,
    dailyGoalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val dark = isDarkSurfaceTheme()
    val goalRatio = (dailyGoalMinutes / (dailyScrollHours * 60f).coerceAtLeast(30f)).coerceIn(0.1f, 0.9f)
    val curveStartY = 0.22f
    val curveEndY = (1f - goalRatio * 0.65f).coerceIn(0.55f, 0.86f)

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(dailyGoalMinutes) {
        revealed = false
        delay(40)
        revealed = true
    }
    val anim by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "habitCurvePop"
    )

    NeoStickerCard(
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = if (dark) Color(0xFF34344D) else InkBlack,
        shadowOffset = 3.dp,
        borderWidth = 1.4.dp,
        cornerRadius = 22.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SimpleLegendItem(PopCoral, "Scroll time")
                SimpleLegendItem(HyperCobalt, "Focus time")
            }
            Spacer(modifier = Modifier.height(12.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                val w = size.width
                val h = size.height
                listOf(0.28f, 0.56f, 0.84f).forEach { y ->
                    drawLine(
                        color = if (dark) Color.White.copy(alpha = 0.08f) else InkBlack.copy(alpha = 0.08f),
                        start = Offset(0f, h * y),
                        end = Offset(w, h * y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                val scrollPath = Path().apply {
                    moveTo(0f, h * curveStartY)
                    cubicTo(w * 0.3f, h * (curveStartY + 0.08f), w * 0.55f, h * curveEndY, w * anim, h * curveEndY)
                }
                drawPath(scrollPath, PopCoral, style = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round))

                val lifePath = Path().apply {
                    moveTo(0f, h * 0.82f)
                    cubicTo(w * 0.35f, h * 0.72f, w * 0.58f, h * 0.24f, w * anim, h * 0.16f)
                }
                drawPath(lifePath, HyperCobalt, style = Stroke(3.4.dp.toPx(), cap = StrokeCap.Round))

                if (anim > 0.9f) {
                    drawCircle(PopCoral, 4.5.dp.toPx(), Offset(w, h * curveEndY))
                    drawCircle(HyperCobalt, 5.dp.toPx(), Offset(w, h * 0.16f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Week 2", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Month 1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Month 6", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun CalmNightArcGraphic(
    bedtimeMinutes: Int,
    wakeMinutes: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val sleepMins = SleepEvaluator.sleepDurationMinutes(bedtimeMinutes, wakeMinutes)
    val hrs = sleepMins / 60
    val mins = sleepMins % 60
    val durationLabel = if (mins == 0) "${hrs}h protected" else "${hrs}h ${mins}m protected"
    val infinite = rememberInfiniteTransition(label = "starsPop")
    val starAlpha by infinite.animateFloat(
        0.35f,
        1f,
        infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "starAlphaPop"
    )

    NeoStickerCard(
        containerColor = MidnightIndigo,
        borderColor = if (enabled) AcidVolt else InkBlack,
        shadowColor = if (enabled) AcidVolt.copy(alpha = 0.35f) else InkBlack,
        shadowOffset = 4.dp,
        borderWidth = 1.6.dp,
        cornerRadius = 24.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(MidnightIndigo, MidnightIndigoMid)))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                val arcW = size.width * 0.78f
                val arcH = size.height * 1.45f
                val left = (size.width - arcW) / 2f
                val top = 12.dp.toPx()
                drawArc(PureWhite.copy(alpha = 0.16f), 180f, 180f, false, Offset(left, top), Size(arcW, arcH), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                if (enabled) {
                    drawArc(Brush.horizontalGradient(listOf(AcidVolt, HyperCobalt, PopCoral)), 180f, 180f, false, Offset(left, top), Size(arcW, arcH), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                }
                listOf(Offset(size.width * 0.16f, 22.dp.toPx()), Offset(size.width * 0.82f, 18.dp.toPx()), Offset(size.width * 0.5f, 10.dp.toPx())).forEach { pos ->
                    drawCircle(AcidVolt.copy(alpha = if (enabled) starAlpha else 0.2f), 2.4.dp.toPx(), pos)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(SleepEvaluator.formatTime12h(bedtimeMinutes), style = MaterialTheme.typography.titleSmall, color = PureWhite)
                Surface(shape = CircleShape, color = if (enabled) AcidVolt else PureWhite.copy(alpha = 0.12f)) {
                    Text(
                        text = if (enabled) durationLabel else "Paused",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enabled) InkBlack else PureWhite.copy(alpha = 0.75f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(SleepEvaluator.formatTime12h(wakeMinutes), style = MaterialTheme.typography.titleSmall, color = PureWhite)
            }
        }
    }
}

@Composable
fun HoldToCommitOrb(
    hintLabel: String,
    holdingLabel: String,
    onCommitted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnCommitted by rememberUpdatedState(onCommitted)
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(
            modifier = Modifier
                .size(172.dp)
                .pointerInput(done) {
                    if (done) return@pointerInput
                    detectTapGestures(
                        onPress = {
                            isHolding = true
                            val job = scope.launch {
                                val stepMs = 16L
                                val totalMs = 1200f
                                var elapsed = holdProgress * totalMs
                                while (isActive && elapsed < totalMs) {
                                    delay(stepMs)
                                    elapsed += stepMs
                                    holdProgress = (elapsed / totalMs).coerceIn(0f, 1f)
                                }
                                if (elapsed >= totalMs && !done) {
                                    done = true
                                    holdProgress = 1f
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    currentOnCommitted()
                                }
                            }
                            try {
                                tryAwaitRelease()
                            } finally {
                                job.cancel()
                                isHolding = false
                                if (!done) holdProgress = 0f
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawCircle(
                    color = if (done) AcidVolt.copy(alpha = 0.25f) else HyperCobalt.copy(alpha = if (isHolding) 0.22f else 0.1f),
                    radius = size.minDimension / 2f - 4.dp.toPx()
                )
                drawArc(HyperCobalt.copy(alpha = 0.2f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                drawArc(if (done) MintSoda else AcidVolt, -90f, 360f * holdProgress, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            FocusLiteMonogramBadge(size = if (isHolding) 94.dp else 102.dp)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = when {
                done -> "$holdingLabel 100%"
                isHolding -> "$holdingLabel ${(holdProgress * 100).roundToInt()}%"
                else -> hintLabel
            },
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (done) HyperCobalt else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Icon-free language picker dialog in the app's original Neo-Pop Zine theme.
 */
@Composable
fun LanguagePickerDialog(
    currentLanguage: AppLanguage,
    title: String,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AppLanguage.availableLanguages) { lang ->
                    val selected = lang == currentLanguage
                    Surface(
                        onClick = {
                            onSelect(lang)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) AcidVolt else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.2.dp, if (selected) InkBlack else Color.Transparent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(lang.flagEmoji, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    lang.nativeName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) InkBlack else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(InkBlack)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
