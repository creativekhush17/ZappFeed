package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode
import com.example.domain.AppLanguage
import com.example.domain.LocalAppStrings
import com.example.ui.FocusUiState
import com.example.ui.components.NeoStickerCard
import com.example.ui.components.StickerTagPill
import com.example.ui.components.StrictHoldUnlockDialog
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.screens.onboarding.LanguagePickerDialog
import com.example.ui.theme.AcidVolt
import com.example.ui.theme.ButterYellow
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.HyperCobaltDeep
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MintSoda
import com.example.ui.theme.OledBlack
import com.example.ui.theme.OledElevated
import com.example.ui.theme.PopCoral
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ZineCream

/**
 * Offline Club — Vibe & Guardrails (Settings).
 * Hyper-Cobalt local-engine status card, tactile Zine/OLED theme previews,
 * and bold Neo-Pop grouped preference cards with pop icon wells.
 */
@Composable
fun SettingsScreen(
    uiState: FocusUiState,
    onToggleStrictMode: (Boolean) -> Unit,
    onSetDailyGoal: (Int) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onRestoreLinkBanner: () -> Unit,
    onClearCookies: () -> Unit,
    onResetHistory: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val prefs = uiState.preferences
    val strings = LocalAppStrings.current
    val currentLanguage = remember(prefs.appLanguageCode) {
        AppLanguage.fromCode(prefs.appLanguageCode)
    }
    val dark = isDarkSurfaceTheme()
    var showStrictUnlockDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showClearCookiesDialog by remember { mutableStateOf(false) }
    var showResetHistoryDialog by remember { mutableStateOf(false) }

    val totalRules = uiState.rules.values.sumOf { it.activeRuleCount() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .widthIn(max = 600.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            StickerTagPill(
                text = "LOCAL",
                backgroundColor = ButterYellow,
                contentColor = InkBlack
            )
        }
        Text(
            text = strings.settingsSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Local-Only Engine Banner
        NeoStickerCard(
            containerColor = HyperCobalt,
            borderColor = if (dark) AcidVolt.copy(alpha = 0.5f) else InkBlack,
            shadowColor = if (dark) AcidVolt.copy(alpha = 0.35f) else InkBlack,
            cornerRadius = 24.dp,
            shadowOffset = 4.dp,
            borderWidth = 1.8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(HyperCobalt, HyperCobaltDeep),
                            start = Offset(0f, 0f),
                            end = Offset(700f, 220f)
                        )
                    )
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AcidVolt)
                        .border(1.4.dp, InkBlack, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "100% Local Engine",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$totalRules shields · 0 trackers · no Accessibility access",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.82f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Theme Selector
        SectionLabel("COLORWAY")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemePreviewCard(
                title = "Zine",
                selected = prefs.themeMode == ThemeMode.LIGHT,
                canvasColor = ZineCream,
                cardColor = HyperCobalt,
                accentColor = AcidVolt,
                testTag = "theme_mode_light",
                onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                modifier = Modifier.weight(1f)
            )
            ThemePreviewCard(
                title = "After Hrs",
                selected = prefs.themeMode == ThemeMode.DARK,
                canvasColor = OledBlack,
                cardColor = OledElevated,
                accentColor = AcidVolt,
                testTag = "theme_mode_dark",
                onClick = { onSetThemeMode(ThemeMode.DARK) },
                modifier = Modifier.weight(1f)
            )
            ThemePreviewCard(
                title = "Auto",
                selected = prefs.themeMode == ThemeMode.SYSTEM,
                canvasColor = ZineCream,
                cardColor = OledElevated,
                accentColor = PopCoral,
                splitPreview = true,
                testTag = "theme_mode_system",
                onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        SectionLabel("GUARDRAILS")
        NeoStickerCard(
            containerColor = MaterialTheme.colorScheme.surface,
            cornerRadius = 24.dp,
            shadowOffset = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconWell(
                        icon = Icons.Outlined.Lock,
                        containerColor = AcidVolt,
                        iconTint = InkBlack
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Strict Scroll Lock",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "5s hold required to disable shields",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.strictModeEnabled,
                        onCheckedChange = { enabled ->
                            if (!enabled) {
                                showStrictUnlockDialog = true
                            } else {
                                onToggleStrictMode(true)
                            }
                        },
                        modifier = Modifier.testTag("settings_strict_mode_toggle"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = InkBlack,
                            checkedTrackColor = AcidVolt,
                            checkedBorderColor = InkBlack
                        )
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                SettingsClickRow(
                    icon = Icons.Outlined.Timer,
                    title = "Daily Social Goal",
                    subtitle = "${prefs.dailyGoalMinutes} minutes per day",
                    iconContainerColor = ButterYellow,
                    tintColor = InkBlack,
                    testTag = "settings_daily_goal_row",
                    onClick = { showGoalDialog = true }
                )

                if (prefs.linkBannerDismissed) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsClickRow(
                        icon = Icons.Outlined.Link,
                        title = "Show Quick Link Bar",
                        subtitle = "Restore \"Drop a link\" on Feed Deck",
                        iconContainerColor = MintSoda,
                        tintColor = InkBlack,
                        testTag = "settings_restore_link_bar",
                        onClick = onRestoreLinkBanner
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                SettingsClickRow(
                    icon = Icons.Rounded.Language,
                    title = strings.languageSettingTitle,
                    subtitle = "${currentLanguage.flagEmoji}  ${currentLanguage.nativeName}",
                    iconContainerColor = AcidVolt,
                    tintColor = InkBlack,
                    testTag = "settings_language_row",
                    onClick = { showLanguageDialog = true }
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                SettingsClickRow(
                    icon = Icons.Rounded.Replay,
                    title = strings.replaySetupTitle,
                    subtitle = strings.replaySetupSub,
                    iconContainerColor = HyperCobalt,
                    tintColor = PureWhite,
                    testTag = "settings_replay_onboarding",
                    onClick = onReplayOnboarding
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        SectionLabel("BROWSER & DATA")
        NeoStickerCard(
            containerColor = MaterialTheme.colorScheme.surface,
            cornerRadius = 24.dp,
            shadowOffset = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingsClickRow(
                    icon = Icons.Outlined.Cookie,
                    title = "Sign Out & Clear Cookies",
                    subtitle = "Clears saved logins across connected apps",
                    iconContainerColor = MintSoda,
                    tintColor = InkBlack,
                    testTag = "settings_clear_cookies",
                    onClick = { showClearCookiesDialog = true }
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                SettingsClickRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Reset Screen Time History",
                    subtitle = "Deletes local 7-day usage & zapped counts",
                    iconContainerColor = PopCoral,
                    tintColor = PureWhite,
                    titleColor = PopCoral,
                    testTag = "settings_reset_history",
                    onClick = { showResetHistoryDialog = true }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "ZappFeed v1.0 · Independent digital wellbeing browser. All usage logs and blocking rules stay strictly on your device. Not affiliated with Meta, Google, Snap, or X.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
        )

        Spacer(modifier = Modifier.height(104.dp))
    }

    if (showStrictUnlockDialog) {
        StrictHoldUnlockDialog(
            actionLabel = "turn off Strict Scroll Lock",
            onUnlocked = {
                onToggleStrictMode(false)
                showStrictUnlockDialog = false
            },
            onDismiss = { showStrictUnlockDialog = false }
        )
    }

    if (showGoalDialog) {
        val goals = listOf(30, 45, 60, 90, 120)
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("Daily Social Goal", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    goals.forEach { mins ->
                        val selected = prefs.dailyGoalMinutes == mins
                        Surface(
                            onClick = {
                                onSetDailyGoal(mins)
                                showGoalDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) AcidVolt
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.2.dp, if (selected) InkBlack else Color.Transparent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "$mins minutes / day",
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
                TextButton(onClick = { showGoalDialog = false }) { Text("Close") }
            }
        )
    }

    if (showClearCookiesDialog) {
        AlertDialog(
            onDismissRequest = { showClearCookiesDialog = false },
            title = { Text("Sign Out Everywhere?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Clears all WebView cookies and saved logins inside ZappFeed so you can switch accounts cleanly.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearCookies()
                        showClearCookiesDialog = false
                    }
                ) { Text("Clear Cookies") }
            },
            dismissButton = {
                TextButton(onClick = { showClearCookiesDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = currentLanguage,
            title = strings.languagePickerTitle,
            onSelect = { lang ->
                onSetLanguage(lang)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showResetHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showResetHistoryDialog = false },
            title = { Text("Reset Screen Time?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Deletes locally saved daily durations and zapped counts. Your blocking rules and sleep schedule stay intact.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetHistory()
                        showResetHistoryDialog = false
                    }
                ) { Text("Reset", color = PopCoral) }
            },
            dismissButton = {
                TextButton(onClick = { showResetHistoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
    )
}

@Composable
private fun IconWell(
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(1.2.dp, InkBlack, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ThemePreviewCard(
    title: String,
    selected: Boolean,
    canvasColor: Color,
    cardColor: Color,
    accentColor: Color,
    testTag: String,
    splitPreview: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeoStickerCard(
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else null,
        shadowOffset = if (selected) 4.dp else 2.dp,
        borderWidth = if (selected) 2.2.dp else 1.4.dp,
        cornerRadius = 20.dp,
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(canvasColor)
                    .border(1.2.dp, InkBlack.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            ) {
                if (splitPreview) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(50.dp)
                            .align(Alignment.CenterEnd)
                            .background(cardColor)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                            .border(1.dp, InkBlack, CircleShape)
                            .align(Alignment.Center)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(22.dp)
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(6.dp))
                            .background(cardColor)
                            .border(1.dp, InkBlack, RoundedCornerShape(6.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .size(width = 18.dp, height = 6.dp)
                                .align(Alignment.CenterStart)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                    }
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(AcidVolt)
                            .border(1.2.dp, InkBlack, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = InkBlack,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SettingsClickRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    iconContainerColor: Color,
    tintColor: Color,
    titleColor: Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconWell(
            icon = icon,
            containerColor = iconContainerColor,
            iconTint = tintColor
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = titleColor ?: MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
