package com.example.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.AgeRange
import com.example.domain.AppLanguage
import com.example.domain.FocusGoal
import com.example.domain.LocalAppStrings
import com.example.domain.OnboardingAudience
import com.example.domain.OnboardingMetrics
import com.example.domain.OnboardingTrigger
import com.example.model.SocialPlatform
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.PureWhite

private const val TOTAL_STEPS = 14
private const val STEP_BUILDING = 11
private const val STEP_SUMMARY = 12
private const val STEP_COMMIT = 13

private enum class OnboardingTimeTarget { BEDTIME, WAKE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    initialBedtimeMinutes: Int,
    initialWakeMinutes: Int,
    onComplete: (
        selectedPlatforms: Set<SocialPlatform>,
        triggers: Set<OnboardingTrigger>,
        focusGoal: FocusGoal,
        ageRange: AgeRange,
        dailyScrollHours: Float,
        dailyGoalMinutes: Int,
        sleepModeEnabled: Boolean,
        bedtimeMinutes: Int,
        wakeMinutes: Int,
        strictModeEnabled: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    var currentStep by remember { mutableIntStateOf(0) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    // 100% manual selection — nothing pre-selected!
    var audience by remember { mutableStateOf<OnboardingAudience?>(null) }
    var ageRange by remember { mutableStateOf<AgeRange?>(null) }
    var selectedPlatforms by remember { mutableStateOf<Set<SocialPlatform>>(emptySet()) }
    var selectedTriggers by remember { mutableStateOf<Set<OnboardingTrigger>>(emptySet()) }
    var focusGoal by remember { mutableStateOf<FocusGoal?>(null) }
    var dailyGoalMinutes by remember { mutableStateOf<Int?>(null) }
    var sleepEnabled by remember { mutableStateOf(false) }

    var dailyScrollHours by remember { mutableFloatStateOf(3.5f) }
    var bedtimeMinutes by remember { mutableIntStateOf(initialBedtimeMinutes) }
    var wakeMinutes by remember { mutableIntStateOf(initialWakeMinutes) }
    var strictModeEnabled by remember { mutableStateOf(false) }
    var timePickerTarget by remember { mutableStateOf<OnboardingTimeTarget?>(null) }

    val stats = remember(dailyScrollHours, ageRange, dailyGoalMinutes) {
        OnboardingMetrics.calculate(
            dailyScrollHours = dailyScrollHours,
            ageRange = ageRange ?: AgeRange.YOUNG_18_22,
            dailyGoalMinutes = dailyGoalMinutes ?: 60
        )
    }

    val canAdvance = when (currentStep) {
        1 -> audience != null
        2 -> ageRange != null
        3 -> selectedPlatforms.isNotEmpty()
        4 -> selectedTriggers.isNotEmpty()
        8 -> focusGoal != null
        9 -> dailyGoalMinutes != null
        else -> true
    }

    val helperHint = when (currentStep) {
        1 -> if (audience == null) strings.selectOneOption else null
        2 -> if (ageRange == null) strings.selectOneOption else null
        3 -> if (selectedPlatforms.isEmpty()) strings.selectAtLeastOne else null
        4 -> if (selectedTriggers.isEmpty()) strings.selectAtLeastOne else null
        8 -> if (focusGoal == null) strings.selectOneOption else null
        9 -> if (dailyGoalMinutes == null) strings.selectOneOption else null
        else -> null
    }

    val progressFraction by animateFloatAsState(
        targetValue = (currentStep + 1f) / TOTAL_STEPS.toFloat(),
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "onboardingProgressCalm"
    )

    BackHandler(enabled = currentStep > 0 && currentStep != STEP_BUILDING) {
        currentStep = (currentStep - 1).coerceAtLeast(0)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Whisper-quiet top bar (no icons, no "STEP X", no "3/14" clutter!)
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentStep > 0 && currentStep != STEP_BUILDING) {
                    TextButton(
                        onClick = { currentStep = (currentStep - 1).coerceAtLeast(0) },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Text(
                            text = "Back",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (currentStep > 0 && currentStep != STEP_BUILDING) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progressFraction)
                                .clip(CircleShape)
                                .background(HyperCobalt)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (currentStep == 0) {
                    Surface(
                        onClick = { showLanguageDialog = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                        modifier = Modifier.height(48.dp).testTag("onboarding_language_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(currentLanguage.flagEmoji, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = currentLanguage.nativeName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { if (forward) it / 6 else -it / 6 } +
                        fadeIn(tween(220))) togetherWith (
                        slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { if (forward) -it / 6 else it / 6 } +
                            fadeOut(tween(180))
                        )
                },
                label = "onboardingStepTransition",
                modifier = Modifier.weight(1f)
            ) { step ->
                when (step) {
                    0 -> WelcomeHeroStep()
                    1 -> AudienceOnboardingStep(
                        selectedAudience = audience,
                        onSelectAudience = { audience = it }
                    )
                    2 -> AgeOnboardingStep(
                        audience = audience,
                        selectedAge = ageRange,
                        onSelectAge = { ageRange = it }
                    )
                    3 -> PickAppsOnboardingStep(
                        audience = audience,
                        selectedPlatforms = selectedPlatforms,
                        onTogglePlatform = { platform ->
                            selectedPlatforms = if (platform in selectedPlatforms) {
                                selectedPlatforms - platform
                            } else {
                                selectedPlatforms + platform
                            }
                        }
                    )
                    4 -> TriggersOnboardingStep(
                        selectedTriggers = selectedTriggers,
                        onToggleTrigger = { trigger ->
                            selectedTriggers = if (trigger in selectedTriggers) {
                                selectedTriggers - trigger
                            } else {
                                selectedTriggers + trigger
                            }
                        }
                    )
                    5 -> ScrollEstimateOnboardingStep(
                        audience = audience,
                        dailyHours = dailyScrollHours,
                        onHoursChanged = { dailyScrollHours = it }
                    )
                    6 -> LifeInWeeksOnboardingStep(stats = stats)
                    7 -> RealityCheckOnboardingStep(stats = stats)
                    8 -> FocusGoalOnboardingStep(
                        selectedGoal = focusGoal,
                        onSelectGoal = { focusGoal = it }
                    )
                    9 -> DailyCapOnboardingStep(
                        dailyGoalMinutes = dailyGoalMinutes,
                        dailyScrollHours = dailyScrollHours,
                        selectedPlatformsCount = selectedPlatforms.size.coerceAtLeast(1),
                        onSelectGoalMinutes = { dailyGoalMinutes = it }
                    )
                    10 -> SleepWindowOnboardingStep(
                        sleepEnabled = sleepEnabled,
                        bedtimeMinutes = bedtimeMinutes,
                        wakeMinutes = wakeMinutes,
                        onToggleSleep = { sleepEnabled = it },
                        onPickBedtime = { timePickerTarget = OnboardingTimeTarget.BEDTIME },
                        onPickWake = { timePickerTarget = OnboardingTimeTarget.WAKE }
                    )
                    STEP_BUILDING -> BuildingPlanOnboardingStep(
                        onFinished = { if (currentStep == STEP_BUILDING) currentStep = STEP_SUMMARY }
                    )
                    STEP_SUMMARY -> SummaryReceiptOnboardingStep(
                        stats = stats,
                        focusGoal = focusGoal ?: FocusGoal.FOCUS,
                        selectedPlatforms = selectedPlatforms.ifEmpty { setOf(SocialPlatform.INSTAGRAM) },
                        sleepEnabled = sleepEnabled,
                        bedtimeMinutes = bedtimeMinutes,
                        wakeMinutes = wakeMinutes
                    )
                    else -> CommitOnboardingStep(
                        strictModeEnabled = strictModeEnabled,
                        onToggleStrictMode = { strictModeEnabled = it },
                        onCommitted = {
                            onComplete(
                                selectedPlatforms.ifEmpty { setOf(SocialPlatform.INSTAGRAM) },
                                selectedTriggers,
                                focusGoal ?: FocusGoal.FOCUS,
                                ageRange ?: AgeRange.YOUNG_18_22,
                                dailyScrollHours,
                                dailyGoalMinutes ?: 60,
                                sleepEnabled,
                                bedtimeMinutes,
                                wakeMinutes,
                                strictModeEnabled
                            )
                        }
                    )
                }
            }

            if (currentStep != STEP_BUILDING && currentStep != STEP_COMMIT) {
                if (helperHint != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = helperHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                val ctaLabel = when (currentStep) {
                    0 -> strings.btnBegin
                    7 -> strings.btnSeeReset
                    10 -> strings.btnBuildShield
                    STEP_SUMMARY -> strings.btnLockPlan
                    else -> strings.btnContinue
                }
                Button(
                    onClick = { currentStep = (currentStep + 1).coerceAtMost(STEP_COMMIT) },
                    enabled = canAdvance,
                    shape = CircleShape,
                    border = if (canAdvance) BorderStroke(1.5.dp, com.example.ui.theme.InkBlack) else null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = com.example.ui.theme.AcidVolt,
                        contentColor = com.example.ui.theme.InkBlack,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("onboarding_next_button")
                ) {
                    Text(ctaLabel, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(18.dp))
            } else {
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = currentLanguage,
            title = strings.languagePickerTitle,
            onSelect = onSelectLanguage,
            onDismiss = { showLanguageDialog = false }
        )
    }

    timePickerTarget?.let { target ->
        val initialMins = if (target == OnboardingTimeTarget.BEDTIME) bedtimeMinutes else wakeMinutes
        val pickerState = rememberTimePickerState(initialHour = initialMins / 60, initialMinute = initialMins % 60)
        AlertDialog(
            onDismissRequest = { timePickerTarget = null },
            title = {
                Text(
                    if (target == OnboardingTimeTarget.BEDTIME) strings.bedtimeLabel else strings.wakeUpLabel,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    val total = pickerState.hour * 60 + pickerState.minute
                    if (target == OnboardingTimeTarget.BEDTIME) bedtimeMinutes = total else wakeMinutes = total
                    timePickerTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { timePickerTarget = null }) { Text("Cancel") } }
        )
    }
}
