package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.DayScheduleEntity
import com.example.domain.SleepEvaluator
import com.example.model.SocialPlatform
import com.example.ui.FocusUiState
import com.example.ui.components.NeoStickerCard
import com.example.ui.components.PlatformBadgeIcon
import com.example.ui.components.StickerTagPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.AcidVolt
import com.example.ui.theme.ButterYellow
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MidnightIndigo
import com.example.ui.theme.MidnightIndigoMid
import com.example.ui.theme.MintSoda
import com.example.ui.theme.PopCoral
import com.example.ui.theme.PopCoralBright
import com.example.ui.theme.PureWhite
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class DragHandle { NONE, BEDTIME, WAKE }
private enum class TimePickTarget { BEDTIME, WAKE }

/**
 * Offline Club — After Hours / Sleep Lock Mode.
 * Midnight-indigo neo-pop hero dial with Acid Volt/Coral glowing arc,
 * 48dp accessible day toggle chips, and bold sticker option cards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepModeScreen(
    uiState: FocusUiState,
    onSetSleepMode: (Boolean) -> Unit,
    onSetSleepTimes: (Int, Int) -> Unit,
    onSetBufferMinutes: (Int) -> Unit,
    onSetReminderEnabled: (Boolean) -> Unit,
    onToggleExemptApp: (SocialPlatform) -> Unit,
    onUpdateDaySchedule: (DayScheduleEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val prefs = uiState.preferences
    val bedtime = prefs.defaultBedtimeMinutes
    val wake = prefs.defaultWakeMinutes
    val durationMinutes = SleepEvaluator.sleepDurationMinutes(bedtime, wake)
    val durationHours = durationMinutes / 60
    val durationRemMins = durationMinutes % 60
    val dark = isDarkSurfaceTheme()

    val exemptApps = SocialPlatform.entries.filter { uiState.ruleFor(it).isExemptFromSleep }

    var showInfoDialog by remember { mutableStateOf(false) }
    var timePickerTarget by remember { mutableStateOf<TimePickTarget?>(null) }
    var showBufferDialog by remember { mutableStateOf(false) }
    var showExemptSheet by remember { mutableStateOf(false) }
    var showDayScheduleSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetReminderEnabled(granted)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .widthIn(max = 600.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "After Hours",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = "How Sleep Mode works",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = "Automatic bedtime lock across feeds",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            StickerTagPill(
                text = if (prefs.sleepModeEnabled) "LIVE" else "PAUSED",
                backgroundColor = if (prefs.sleepModeEnabled) AcidVolt else MaterialTheme.colorScheme.surfaceContainer,
                contentColor = if (prefs.sleepModeEnabled) InkBlack else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Atmospheric Midnight Indigo Hero Clock Dial Card
        NeoStickerCard(
            containerColor = MidnightIndigo,
            borderColor = if (dark) AcidVolt.copy(alpha = 0.45f) else InkBlack,
            shadowColor = if (dark) AcidVolt.copy(alpha = 0.3f) else InkBlack,
            cornerRadius = 30.dp,
            shadowOffset = 5.dp,
            borderWidth = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(MidnightIndigoMid, MidnightIndigo)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SleepCircularClockDial(
                    bedtimeMinutes = bedtime,
                    wakeMinutes = wake,
                    durationHours = durationHours,
                    durationRemMins = durationRemMins,
                    sleepEnabled = prefs.sleepModeEnabled,
                    onTimesChanged = onSetSleepTimes,
                    modifier = Modifier
                        .size(248.dp)
                        .testTag("sleep_circular_dial")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Bedtime & Wake Floating Pop Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { timePickerTarget = TimePickTarget.BEDTIME },
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhite.copy(alpha = 0.08f),
                        border = BorderStroke(1.2.dp, AcidVolt.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sleep_bedtime_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = AcidVolt,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "BEDTIME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcidVolt
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = SleepEvaluator.formatTime12h(bedtime),
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite
                            )
                        }
                    }

                    Surface(
                        onClick = { timePickerTarget = TimePickTarget.WAKE },
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhite.copy(alpha = 0.08f),
                        border = BorderStroke(1.2.dp, PopCoral.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sleep_wake_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = null,
                                    tint = PopCoral,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "WAKE UP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PopCoralBright
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = SleepEvaluator.formatTime12h(wake),
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Weekly Schedule Sticker Card (48dp accessible touch targets)
        NeoStickerCard(
            containerColor = MaterialTheme.colorScheme.surface,
            cornerRadius = 24.dp,
            shadowOffset = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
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
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = HyperCobalt,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Weekly Schedule",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = { showDayScheduleSheet = true },
                        modifier = Modifier.testTag("sleep_custom_schedule_button")
                    ) {
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.labelLarge,
                            color = HyperCobalt
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val orderedDays = uiState.daySchedules.sortedBy { it.dayOfWeek }
                    orderedDays.forEach { sched ->
                        val shortLetter = SleepEvaluator.dayName(sched.dayOfWeek).take(1)
                        Surface(
                            onClick = { onUpdateDaySchedule(sched.copy(enabled = !sched.enabled)) },
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (sched.enabled) AcidVolt
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (sched.enabled) InkBlack
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = shortLetter,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (sched.enabled) InkBlack
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3 Pop Control Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SleepOptionCard(
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (prefs.sleepReminderEnabled) InkBlack
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = "Alarm",
                value = if (prefs.sleepReminderEnabled) "ON" else "OFF",
                highlighted = prefs.sleepReminderEnabled,
                highlightColor = ButterYellow,
                testTag = "sleep_alarm_card",
                onClick = {
                    if (!prefs.sleepReminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onSetReminderEnabled(!prefs.sleepReminderEnabled)
                    }
                },
                modifier = Modifier.weight(1f)
            )

            SleepOptionCard(
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.HourglassTop,
                        contentDescription = null,
                        tint = if (prefs.sleepBufferMinutes > 0) InkBlack
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = "Buffer",
                value = if (prefs.sleepBufferMinutes == 0) "OFF" else "${prefs.sleepBufferMinutes}m",
                highlighted = prefs.sleepBufferMinutes > 0,
                highlightColor = MintSoda,
                testTag = "sleep_buffer_card",
                onClick = { showBufferDialog = true },
                modifier = Modifier.weight(1f)
            )

            SleepOptionCard(
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = if (exemptApps.isNotEmpty()) InkBlack
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = "Exempt",
                value = if (exemptApps.isEmpty()) "NONE" else "${exemptApps.size} APP${if (exemptApps.size > 1) "S" else ""}",
                highlighted = exemptApps.isNotEmpty(),
                highlightColor = AcidVolt,
                testTag = "sleep_exempt_card",
                onClick = { showExemptSheet = true },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Master Toggle CTA Button
        Button(
            onClick = { onSetSleepMode(!prefs.sleepModeEnabled) },
            shape = CircleShape,
            border = BorderStroke(1.8.dp, InkBlack),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (prefs.sleepModeEnabled) PopCoral else AcidVolt,
                contentColor = if (prefs.sleepModeEnabled) PureWhite else InkBlack
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("sleep_master_toggle_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.PowerSettingsNew,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (prefs.sleepModeEnabled) "Pause After Hours" else "Activate After Hours",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
        }

        Spacer(modifier = Modifier.height(104.dp))
    }

    // TimePicker Dialog
    timePickerTarget?.let { target ->
        val initialMins = if (target == TimePickTarget.BEDTIME) bedtime else wake
        val pickerState = rememberTimePickerState(
            initialHour = initialMins / 60,
            initialMinute = initialMins % 60,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { timePickerTarget = null },
            title = {
                Text(
                    text = if (target == TimePickTarget.BEDTIME) "Set Bedtime" else "Set Wake Time",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val chosen = pickerState.hour * 60 + pickerState.minute
                        if (target == TimePickTarget.BEDTIME) {
                            onSetSleepTimes(chosen, wake)
                        } else {
                            onSetSleepTimes(bedtime, chosen)
                        }
                        timePickerTarget = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { timePickerTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Buffer Selector Dialog
    if (showBufferDialog) {
        val options = listOf(0, 15, 30, 45, 60)
        AlertDialog(
            onDismissRequest = { showBufferDialog = false },
            title = { Text("Wind-Down Buffer", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Lock feeds before bedtime so your brain actually powers down.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    options.forEach { mins ->
                        val selected = prefs.sleepBufferMinutes == mins
                        Surface(
                            onClick = {
                                onSetBufferMinutes(mins)
                                showBufferDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) AcidVolt
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.2.dp, if (selected) InkBlack else Color.Transparent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (mins == 0) "No buffer (lock at bedtime)" else "$mins minutes before bedtime",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) InkBlack
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBufferDialog = false }) { Text("Close") }
            }
        )
    }

    // Exempt Apps Sheet
    if (showExemptSheet) {
        ModalBottomSheet(
            onDismissRequest = { showExemptSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text("Exempt Apps", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Exempt apps stay open during After Hours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                SocialPlatform.entries.forEach { platform ->
                    val exempt = uiState.ruleFor(platform).isExemptFromSleep
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleExemptApp(platform) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadgeIcon(platform = platform, size = 34.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = platform.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Checkbox(
                            checked = exempt,
                            onCheckedChange = { onToggleExemptApp(platform) }
                        )
                    }
                }
            }
        }
    }

    // Day Schedule Sheet
    if (showDayScheduleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDayScheduleSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text("Schedule by Day", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Pick which nights After Hours locks your social feeds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.4.dp, InkBlack)
                ) {
                    Column {
                        uiState.daySchedules.forEachIndexed { idx, sched ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = SleepEvaluator.dayName(sched.dayOfWeek),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (sched.enabled) {
                                            "${SleepEvaluator.formatTime12h(bedtime)} – ${SleepEvaluator.formatTime12h(wake)}"
                                        } else {
                                            "Off"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = sched.enabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateDaySchedule(sched.copy(enabled = enabled))
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = InkBlack,
                                        checkedTrackColor = AcidVolt,
                                        checkedBorderColor = InkBlack
                                    )
                                )
                            }
                            if (idx < uiState.daySchedules.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("About After Hours", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Drag the volt moon (Bedtime) or coral bell (Wake) around the 24-hour dial — or tap either tile below. ZappFeed locks distracting feeds until morning so you can actually rest.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) { Text("Got it") }
            }
        )
    }
}

@Composable
private fun SleepCircularClockDial(
    bedtimeMinutes: Int,
    wakeMinutes: Int,
    durationHours: Int,
    durationRemMins: Int,
    sleepEnabled: Boolean,
    onTimesChanged: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestBed by rememberUpdatedState(bedtimeMinutes)
    val latestWake by rememberUpdatedState(wakeMinutes)
    val latestOnChanged by rememberUpdatedState(onTimesChanged)

    var activeHandle by remember { mutableStateOf(DragHandle.NONE) }
    var draftBed by remember(bedtimeMinutes) { mutableIntStateOf(bedtimeMinutes) }
    var draftWake by remember(wakeMinutes) { mutableIntStateOf(wakeMinutes) }

    fun minutesToAngleRad(mins: Int): Double {
        val deg = (mins / 1440.0) * 360.0 - 90.0
        return deg * PI / 180.0
    }

    fun offsetToMinutesSnapped(pos: Offset, center: Offset): Int {
        val angleDeg = Math.toDegrees(atan2((pos.y - center.y).toDouble(), (pos.x - center.x).toDouble()))
        val normalized = ((angleDeg + 90.0) % 360.0 + 360.0) % 360.0
        val rawMins = (normalized / 360.0) * 1440.0
        return (((rawMins / 15.0).roundToInt() * 15) % 1440 + 1440) % 1440
    }

    Box(
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { startOffset ->
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = (minOf(size.width, size.height) / 2f) - 22.dp.toPx()
                    val bedRad = minutesToAngleRad(latestBed)
                    val wakeRad = minutesToAngleRad(latestWake)
                    val bedPos = Offset(
                        center.x + (radius * cos(bedRad)).toFloat(),
                        center.y + (radius * sin(bedRad)).toFloat()
                    )
                    val wakePos = Offset(
                        center.x + (radius * cos(wakeRad)).toFloat(),
                        center.y + (radius * sin(wakeRad)).toFloat()
                    )
                    val distBed = hypot(startOffset.x - bedPos.x, startOffset.y - bedPos.y)
                    val distWake = hypot(startOffset.x - wakePos.x, startOffset.y - wakePos.y)
                    activeHandle = if (distBed <= distWake) DragHandle.BEDTIME else DragHandle.WAKE
                },
                onDragEnd = {
                    latestOnChanged(draftBed, draftWake)
                    activeHandle = DragHandle.NONE
                },
                onDragCancel = {
                    activeHandle = DragHandle.NONE
                },
                onDrag = { change, _ ->
                    change.consume()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val snapped = offsetToMinutesSnapped(change.position, center)
                    when (activeHandle) {
                        DragHandle.BEDTIME -> {
                            draftBed = snapped
                            latestOnChanged(draftBed, draftWake)
                        }
                        DragHandle.WAKE -> {
                            draftWake = snapped
                            latestOnChanged(draftBed, draftWake)
                        }
                        DragHandle.NONE -> {}
                    }
                }
            )
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 24.dp.toPx()
            val radius = (minOf(size.width, size.height) / 2f) - strokeW
            val center = Offset(size.width / 2f, size.height / 2f)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            drawCircle(
                color = PureWhite.copy(alpha = 0.09f),
                radius = radius,
                center = center,
                style = Stroke(width = strokeW)
            )

            // Crisp clock tick marks
            val innerTickOuter = radius - strokeW * 0.72f
            val innerTickInner = innerTickOuter - 6.dp.toPx()
            for (h in 0 until 24) {
                val rad = (h * 15.0 - 90.0) * PI / 180.0
                val isMajor = h % 6 == 0
                val startR = if (isMajor) innerTickInner - 3.dp.toPx() else innerTickInner
                drawLine(
                    color = if (isMajor) AcidVolt.copy(alpha = 0.8f)
                    else PureWhite.copy(alpha = 0.2f),
                    start = Offset(
                        center.x + (startR * cos(rad)).toFloat(),
                        center.y + (startR * sin(rad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (innerTickOuter * cos(rad)).toFloat(),
                        center.y + (innerTickOuter * sin(rad)).toFloat()
                    ),
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Neon sweep gradient arc
            val startAngle = (draftBed / 1440f) * 360f - 90f
            val sweepMinutes = SleepEvaluator.sleepDurationMinutes(draftBed, draftWake)
            val sweepAngle = (sweepMinutes / 1440f) * 360f

            drawArc(
                brush = if (sleepEnabled) {
                    Brush.sweepGradient(
                        listOf(HyperCobalt, AcidVolt, MintSoda, HyperCobalt)
                    )
                } else {
                    Brush.sweepGradient(
                        listOf(PureWhite.copy(alpha = 0.28f), PureWhite.copy(alpha = 0.28f))
                    )
                },
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Bedtime handle (Acid Volt moon)
            val bedRad = minutesToAngleRad(draftBed)
            val bedCenter = Offset(
                center.x + (radius * cos(bedRad)).toFloat(),
                center.y + (radius * sin(bedRad)).toFloat()
            )
            drawCircle(color = MidnightIndigo, radius = 15.dp.toPx(), center = bedCenter)
            drawCircle(color = AcidVolt, radius = 15.dp.toPx(), center = bedCenter, style = Stroke(width = 2.4.dp.toPx()))
            drawCircle(color = AcidVolt, radius = 5.5.dp.toPx(), center = bedCenter)
            drawCircle(
                color = MidnightIndigo,
                radius = 4.5.dp.toPx(),
                center = Offset(bedCenter.x + 2.8.dp.toPx(), bedCenter.y - 1.8.dp.toPx())
            )

            // Wake handle (Pop Coral dot)
            val wakeRad = minutesToAngleRad(draftWake)
            val wakeCenter = Offset(
                center.x + (radius * cos(wakeRad)).toFloat(),
                center.y + (radius * sin(wakeRad)).toFloat()
            )
            drawCircle(color = MidnightIndigo, radius = 15.dp.toPx(), center = wakeCenter)
            drawCircle(color = PopCoral, radius = 15.dp.toPx(), center = wakeCenter, style = Stroke(width = 2.4.dp.toPx()))
            drawCircle(color = PopCoral, radius = 6.dp.toPx(), center = wakeCenter)
        }

        Text(
            text = "0",
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 52.dp)
        )
        Text(
            text = "6",
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 52.dp)
        )
        Text(
            text = "12",
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 52.dp)
        )
        Text(
            text = "18",
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 48.dp)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (durationRemMins == 0) "${durationHours}h" else "${durationHours}h ${durationRemMins}m",
                style = MaterialTheme.typography.headlineLarge,
                color = PureWhite
            )
            Text(
                text = "OFFLINE WINDOW",
                style = MaterialTheme.typography.labelSmall,
                color = AcidVolt
            )
        }
    }
}

@Composable
private fun SleepOptionCard(
    icon: @Composable () -> Unit,
    label: String,
    value: String,
    highlighted: Boolean,
    highlightColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeoStickerCard(
        containerColor = if (highlighted) highlightColor else MaterialTheme.colorScheme.surface,
        cornerRadius = 20.dp,
        shadowOffset = 3.dp,
        onClick = onClick,
        modifier = modifier
            .height(100.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) InkBlack else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) InkBlack.copy(alpha = 0.72f)
                else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
