package com.example.ui.screens.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AgeRange
import com.example.domain.AppStrings
import com.example.domain.FocusGoal
import com.example.domain.LocalAppStrings
import com.example.domain.OnboardingAudience
import com.example.domain.OnboardingMetrics
import com.example.domain.OnboardingStats
import com.example.domain.OnboardingTrigger
import com.example.domain.SleepEvaluator
import com.example.model.SocialPlatform
import com.example.ui.components.FocusLiteMonogramBadge
import com.example.ui.components.NeoStickerCard
import com.example.ui.components.StickerTagPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.AcidVolt
import com.example.ui.theme.ButterYellow
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.HyperCobaltDeep
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MintSoda
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Page 0: Original Neo-Pop Zine Welcome hero — NO 3-dot indicator, NO decorative icons.
 */
@Composable
fun WelcomeHeroStep(modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FocusLiteMonogramBadge(size = 94.dp)
        Spacer(modifier = Modifier.height(24.dp))
        StickerTagPill(
            text = "ZERO RABBIT HOLES",
            backgroundColor = AcidVolt,
            contentColor = InkBlack
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = strings.slide0Title,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = strings.slide0Tagline,
            style = MaterialTheme.typography.titleMedium,
            color = HyperCobalt,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = strings.slide0Sub,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = "INSTAGRAM · YOUTUBE · SNAPCHAT · X",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Page 1: Who is this for? (Myself / For my kids — Neo-Pop style, manual, zero icons).
 */
@Composable
fun AudienceOnboardingStep(
    selectedAudience: OnboardingAudience?,
    onSelectAudience: (OnboardingAudience) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val options = listOf(
        Triple(OnboardingAudience.MYSELF, strings.audienceMyself, strings.audienceMyselfSub),
        Triple(OnboardingAudience.KIDS, strings.audienceKids, strings.audienceKidsSub)
    )

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CleanPageHeader(strings.audienceTitle, strings.audienceSub)
        Spacer(modifier = Modifier.height(26.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            options.forEach { (audience, title, sub) ->
                PopSelectableRow(
                    title = title,
                    subtitle = sub,
                    selected = audience == selectedAudience,
                    testTag = "onboarding_audience_${audience.id}",
                    onClick = { onSelectAudience(audience) }
                )
            }
        }
    }
}

/**
 * Page 2: How old are you? (Dedicated age page — Neo-Pop style, manual, zero icons).
 */
@Composable
fun AgeOnboardingStep(
    audience: OnboardingAudience?,
    selectedAge: AgeRange?,
    onSelectAge: (AgeRange) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val title = if (audience == OnboardingAudience.KIDS) strings.ageTitleKids else strings.ageTitleSelf
    val subtitles = mapOf(
        AgeRange.TEEN_13_17 to strings.ageSub13,
        AgeRange.YOUNG_18_22 to strings.ageSub18,
        AgeRange.TWENTIES_23_29 to strings.ageSub23,
        AgeRange.ADULT_30_PLUS to strings.ageSub30
    )

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CleanPageHeader(title, strings.ageSub)
        Spacer(modifier = Modifier.height(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AgeRange.entries.forEach { range ->
                PopSelectableRow(
                    title = range.label,
                    subtitle = subtitles[range].orEmpty(),
                    selected = range == selectedAge,
                    testTag = "onboarding_age_${range.label}",
                    onClick = { onSelectAge(range) }
                )
            }
        }
    }
}

/**
 * Page 3: Which apps waste your time? (Manual multi-select, zero icons).
 */
@Composable
fun PickAppsOnboardingStep(
    audience: OnboardingAudience?,
    selectedPlatforms: Set<SocialPlatform>,
    onTogglePlatform: (SocialPlatform) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val title = if (audience == OnboardingAudience.KIDS) strings.appsTitleKids else strings.appsTitleSelf
    val descriptions = mapOf(
        SocialPlatform.INSTAGRAM to "Reels, Explore & suggested posts",
        SocialPlatform.YOUTUBE to "Shorts & endless autoplay queues",
        SocialPlatform.SNAPCHAT to "Spotlight & Discover stories",
        SocialPlatform.X to "For You & algorithmic threads"
    )

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CleanPageHeader(title, strings.appsSub)
        Spacer(modifier = Modifier.height(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SocialPlatform.entries.forEach { platform ->
                PopSelectableRow(
                    title = platform.displayName,
                    subtitle = descriptions[platform].orEmpty(),
                    selected = platform in selectedPlatforms,
                    testTag = "onboarding_app_${platform.id}",
                    onClick = { onTogglePlatform(platform) }
                )
            }
        }
    }
}

/**
 * Page 4: What triggers scrolling most? (Manual multi-select, zero icons).
 */
@Composable
fun TriggersOnboardingStep(
    selectedTriggers: Set<OnboardingTrigger>,
    onToggleTrigger: (OnboardingTrigger) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CleanPageHeader(strings.triggersTitle, strings.triggersSub)
        Spacer(modifier = Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OnboardingTrigger.entries.forEach { trigger ->
                PopSelectableRow(
                    title = trigger.title,
                    subtitle = trigger.subtitle,
                    selected = trigger in selectedTriggers,
                    testTag = "onboarding_trigger_${trigger.id}",
                    onClick = { onToggleTrigger(trigger) }
                )
            }
        }
    }
}

/**
 * Page 5: How much time slips away doomscrolling? (Neo-Pop dial + slider).
 */
@Composable
fun ScrollEstimateOnboardingStep(
    audience: OnboardingAudience?,
    dailyHours: Float,
    onHoursChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val title = if (audience == OnboardingAudience.KIDS) strings.scrollTitleKids else strings.scrollTitleSelf

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CleanPageHeader(title, strings.scrollSub)
        Spacer(modifier = Modifier.height(30.dp))
        ScrollClockDial(hours = dailyHours)
        Spacer(modifier = Modifier.height(16.dp))
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer) {
            Text(
                text = OnboardingMetrics.scrollMoodLabel(dailyHours),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Slider(
            value = dailyHours,
            onValueChange = { onHoursChanged(((it * 2f).roundToInt() / 2f).coerceIn(0.5f, 8f)) },
            valueRange = 0.5f..8f,
            colors = SliderDefaults.colors(
                thumbColor = HyperCobalt,
                activeTrackColor = HyperCobalt,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier.fillMaxWidth().testTag("onboarding_hours_slider")
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("30m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("8h+", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Page 6: Your life in weeks (Neo-Pop theme animated grid).
 */
@Composable
fun LifeInWeeksOnboardingStep(
    stats: OnboardingStats,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CleanPageHeader(strings.weeksTitle, strings.weeksSub)
        Spacer(modifier = Modifier.height(20.dp))
        LifeInWeeksGrid(stats = stats, strings = strings)
    }
}

/**
 * Page 7: Reality Check ("What that quietly adds up to") in the original Neo-Pop Zine palette.
 */
@Composable
fun RealityCheckOnboardingStep(
    stats: OnboardingStats,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CleanPageHeader(strings.costTitle, strings.costSub)
        Spacer(modifier = Modifier.height(20.dp))
        CalmCostBreakdownVisual(stats = stats, strings = strings)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = strings.reclaimCallout,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Page 8: Priority cards in the original NeoStickerCard style with CUSTOM EDITORIAL IMAGES (zero icons!).
 */
@Composable
fun FocusGoalOnboardingStep(
    selectedGoal: FocusGoal?,
    onSelectGoal: (FocusGoal) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val dark = isDarkSurfaceTheme()

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CleanPageHeader(strings.goalTitle, strings.goalSub)
        Spacer(modifier = Modifier.height(20.dp))
        FocusGoal.entries.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { goal ->
                    val selected = goal == selectedGoal
                    val (gTitle, gSub) = goalStrings(goal, strings)
                    val accent = when (goal) {
                        FocusGoal.SLEEP -> HyperCobalt
                        FocusGoal.FOCUS -> AcidVolt
                        FocusGoal.PRESENT -> MintSoda
                        FocusGoal.CREATE -> ButterYellow
                    }
                    val onAccent = if (goal == FocusGoal.SLEEP) PureWhite else InkBlack
                    val imageRes = when (goal) {
                        FocusGoal.SLEEP -> R.drawable.img_priority_sleep_1798016698072
                        FocusGoal.FOCUS -> R.drawable.img_priority_focus_1798016696915
                        FocusGoal.PRESENT -> R.drawable.img_priority_present_1798016698598
                        FocusGoal.CREATE -> R.drawable.img_priority_create_1798016706596
                    }

                    NeoStickerCard(
                        containerColor = if (selected) accent else MaterialTheme.colorScheme.surface,
                        borderColor = if (selected) InkBlack else (if (dark) Color(0xFF34344D) else InkBlack.copy(alpha = 0.2f)),
                        shadowOffset = if (selected) 4.dp else 1.dp,
                        borderWidth = if (selected) 1.8.dp else 1.2.dp,
                        cornerRadius = 22.dp,
                        onClick = { onSelectGoal(goal) },
                        modifier = Modifier.weight(1f).testTag("onboarding_goal_${goal.id}")
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(topStart = 21.dp, topEnd = 21.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = imageRes),
                                    contentDescription = gTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) AcidVolt else PureWhite.copy(alpha = 0.8f))
                                        .border(1.5.dp, InkBlack, CircleShape)
                                )
                            }
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = gTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) onAccent else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = gSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) onAccent.copy(alpha = 0.84f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun goalStrings(goal: FocusGoal, s: AppStrings): Pair<String, String> = when (goal) {
    FocusGoal.SLEEP -> s.goalSleep to s.goalSleepSub
    FocusGoal.FOCUS -> s.goalFocus to s.goalFocusSub
    FocusGoal.PRESENT -> s.goalPresent to s.goalPresentSub
    FocusGoal.CREATE -> s.goalCreate to s.goalCreateSub
}

/**
 * Page 9: Daily Limit styled in the app's original Neo-Pop Zine palette (zero icons).
 */
@Composable
fun DailyCapOnboardingStep(
    dailyGoalMinutes: Int?,
    dailyScrollHours: Float,
    selectedPlatformsCount: Int,
    onSelectGoalMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val options = listOf(30, 45, 60, 90)
    val previewMins = dailyGoalMinutes ?: 60
    val stats = OnboardingMetrics.calculate(dailyScrollHours, AgeRange.YOUNG_18_22, previewMins)

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CleanPageHeader(strings.capTitle, strings.capSub)
        Spacer(modifier = Modifier.height(20.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (dailyGoalMinutes != null) "${dailyGoalMinutes} min" else "—",
                style = MaterialTheme.typography.displayLarge,
                color = if (dailyGoalMinutes != null) HyperCobalt else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            )
            Text(
                text = if (dailyGoalMinutes != null) {
                    "~${(dailyGoalMinutes / selectedPlatformsCount.coerceAtLeast(1)).coerceAtLeast(10)}m${strings.perAppSuffix}  ·  ${stats.reductionPercent}% ${strings.estCutLabel.lowercase()}"
                } else {
                    "choose a daily limit below"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { mins ->
                val selected = mins == dailyGoalMinutes
                Surface(
                    onClick = { onSelectGoalMinutes(mins) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) AcidVolt else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 1.8.dp else 1.1.dp,
                        color = if (selected) InkBlack else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.weight(1f).height(60.dp).testTag("onboarding_cap_$mins")
                ) {
                    Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${mins}m",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) InkBlack else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "/ day",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) InkBlack.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        MinimalWeeklyBreakdown(
            dailyScrollHours = dailyScrollHours,
            dailyGoalMinutes = previewMins,
            visible = dailyGoalMinutes != null,
            strings = strings
        )
        if (dailyGoalMinutes != null) {
            Spacer(modifier = Modifier.height(12.dp))
        }
        MinimalHabitCurveCanvas(
            dailyScrollHours = dailyScrollHours,
            dailyGoalMinutes = previewMins
        )
    }
}

/**
 * Page 10: Night Window in original MidnightIndigo Neo-Pop style (zero icons).
 */
@Composable
fun SleepWindowOnboardingStep(
    sleepEnabled: Boolean,
    bedtimeMinutes: Int,
    wakeMinutes: Int,
    onToggleSleep: (Boolean) -> Unit,
    onPickBedtime: () -> Unit,
    onPickWake: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CleanPageHeader(strings.sleepTitle, strings.sleepSub)
        Spacer(modifier = Modifier.height(22.dp))
        CalmNightArcGraphic(bedtimeMinutes, wakeMinutes, sleepEnabled)
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.autoNightLock, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(strings.autoNightLockSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = sleepEnabled,
                    onCheckedChange = onToggleSleep,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = InkBlack,
                        checkedTrackColor = AcidVolt,
                        checkedBorderColor = InkBlack
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CleanTimeCard(strings.bedtimeLabel, SleepEvaluator.formatTime12h(bedtimeMinutes), onPickBedtime, Modifier.weight(1f))
            CleanTimeCard(strings.wakeUpLabel, SleepEvaluator.formatTime12h(wakeMinutes), onPickWake, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CleanTimeCard(label: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/**
 * Page 11: Arming shields animation (zero icons, crisp dot checklist).
 */
@Composable
fun BuildingPlanOnboardingStep(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    var activeStep by remember { mutableIntStateOf(0) }
    val checklist = listOf(strings.build1, strings.build2, strings.build3)

    LaunchedEffect(Unit) {
        delay(550); activeStep = 1
        delay(600); activeStep = 2
        delay(600); activeStep = 3
        delay(320); onFinished()
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(124.dp)) {
            CircularProgressIndicator(
                progress = { (activeStep / 3f).coerceIn(0.15f, 1f) },
                strokeWidth = 7.dp,
                color = HyperCobalt,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxSize()
            )
            FocusLiteMonogramBadge(size = 78.dp)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = strings.buildingTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            checklist.forEachIndexed { index, text ->
                val done = activeStep > index
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (done) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.2.dp, if (done) AcidVolt else Color.Transparent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (done) HyperCobalt else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                        )
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Page 12: Reset summary receipt in original HyperCobalt NeoStickerCard style (zero icons).
 */
@Composable
fun SummaryReceiptOnboardingStep(
    stats: OnboardingStats,
    focusGoal: FocusGoal,
    selectedPlatforms: Set<SocialPlatform>,
    sleepEnabled: Boolean,
    bedtimeMinutes: Int,
    wakeMinutes: Int,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var animateCount by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateCount = true }
    val countDays by animateIntAsState(
        targetValue = if (animateCount) stats.daysBackPerYear else 0,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "daysCountPop"
    )

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CleanPageHeader(strings.receiptTitle, strings.receiptSub)
        Spacer(modifier = Modifier.height(20.dp))
        NeoStickerCard(
            containerColor = HyperCobalt,
            borderColor = InkBlack,
            shadowOffset = 4.dp,
            cornerRadius = 26.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(HyperCobalt, HyperCobaltDeep)))
                    .padding(22.dp)
            ) {
                StickerTagPill(goalStrings(focusGoal, strings).first.uppercase(), AcidVolt, InkBlack)
                Spacer(modifier = Modifier.height(14.dp))
                Text("$countDays ${strings.daysSavedUnit}", style = MaterialTheme.typography.displayLarge, color = PureWhite)
                Text(strings.everyYearSub, style = MaterialTheme.typography.bodyMedium, color = PureWhite.copy(alpha = 0.85f))
                Spacer(modifier = Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReceiptStatPill("LIMIT", "${stats.dailyGoalMinutes}m", Modifier.weight(1f))
                    ReceiptStatPill("CUT", "-${stats.reductionPercent}%", Modifier.weight(1f))
                    ReceiptStatPill("APPS", "${selectedPlatforms.size}/4", Modifier.weight(1f))
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReceiptRow("Apps", selectedPlatforms.joinToString(", ") { it.displayName })
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                ReceiptRow(
                    "After Hours",
                    if (sleepEnabled) "${SleepEvaluator.formatTime12h(bedtimeMinutes)} – ${SleepEvaluator.formatTime12h(wakeMinutes)}" else "Off"
                )
            }
        }
    }
}

@Composable
private fun ReceiptStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = PureWhite.copy(alpha = 0.14f), modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = AcidVolt)
            Text(value, style = MaterialTheme.typography.titleMedium, color = PureWhite)
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End)
    }
}

/**
 * Page 13: Final commitment in original AcidVolt Neo-Pop theme (zero icons).
 */
@Composable
fun CommitOnboardingStep(
    strictModeEnabled: Boolean,
    onToggleStrictMode: (Boolean) -> Unit,
    onCommitted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        StickerTagPill("FINAL STEP", AcidVolt, InkBlack)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = strings.commitTitle,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = strings.commitSub,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Spacer(modifier = Modifier.height(26.dp))
        HoldToCommitOrb(
            hintLabel = strings.holdHint,
            holdingLabel = strings.holdProgress,
            onCommitted = onCommitted
        )
        Spacer(modifier = Modifier.height(20.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth().clickable { onToggleStrictMode(!strictModeEnabled) }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.strictLockTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(strings.strictLockSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = strictModeEnabled,
                    onCheckedChange = onToggleStrictMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = InkBlack,
                        checkedTrackColor = AcidVolt,
                        checkedBorderColor = InkBlack
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onCommitted,
            shape = CircleShape,
            border = BorderStroke(1.5.dp, InkBlack),
            colors = ButtonDefaults.buttonColors(containerColor = AcidVolt, contentColor = InkBlack),
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("onboarding_finish_button")
        ) {
            Text(strings.btnEnterApp, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/**
 * Clean header with zero "STEP X" kicker, using original BricolageGrotesque display typeface.
 */
@Composable
private fun CleanPageHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Original Neo-Pop selectable row (AcidVolt highlight, InkBlack outline, zero icons).
 */
@Composable
private fun PopSelectableRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val dark = isDarkSurfaceTheme()
    val selectedBg = if (dark) Color(0xFF1F2A10) else Color(0xFFF3FFD0)
    val selectedBorder = if (dark) AcidVolt else InkBlack
    val unselectedBorder = if (dark) Color(0xFF34344D) else InkBlack.copy(alpha = 0.16f)

    NeoStickerCard(
        containerColor = if (selected) selectedBg else MaterialTheme.colorScheme.surface,
        borderColor = if (selected) selectedBorder else unselectedBorder,
        shadowOffset = if (selected) 3.dp else 0.dp,
        borderWidth = if (selected) 1.8.dp else 1.2.dp,
        cornerRadius = 20.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) AcidVolt else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) InkBlack else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(InkBlack)
                    )
                }
            }
        }
    }
}
