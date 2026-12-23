package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PlatformRuleEntity
import com.example.domain.SleepEvaluator
import com.example.model.SocialPlatform
import com.example.ui.FocusUiState
import com.example.ui.components.NeoStickerCard
import com.example.ui.components.PlatformBadgeIcon
import com.example.ui.components.PlatformRulesBottomSheet
import com.example.ui.components.StickerTagPill
import com.example.ui.components.platformPopPalette
import com.example.ui.theme.AcidVolt
import com.example.ui.theme.ButterYellow
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MintSoda
import com.example.ui.theme.PureWhite
import kotlin.math.roundToInt

/**
 * Offline Club — Creator App Vault (Loadout Switchboard).
 * Pop-tinted Neo-Sticker cards with live shield toggles, chunky budget meters, and quick rule tuning.
 */
@Composable
fun PickAppsScreen(
    uiState: FocusUiState,
    onToggleConnected: (SocialPlatform) -> Unit,
    onUpdateRule: (PlatformRuleEntity) -> Unit,
    onUpdateDailyLimit: (SocialPlatform, Int) -> Unit,
    onOpenLink: (String) -> Boolean,
    onDone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showInfoDialog by remember { mutableStateOf(false) }
    var showLimitsSheet by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var editingRulePlatform by remember { mutableStateOf<SocialPlatform?>(null) }

    val connectedCount = SocialPlatform.entries.count { uiState.ruleFor(it).isConnected }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .widthIn(max = 600.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Header + Loadout Badge + Save Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "App Vault",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    StickerTagPill(
                        text = "$connectedCount/${SocialPlatform.entries.size}",
                        backgroundColor = AcidVolt,
                        contentColor = InkBlack
                    )
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = "How App Vault works",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = "Choose apps & active shields",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                onClick = onDone,
                shape = CircleShape,
                color = AcidVolt,
                border = BorderStroke(1.6.dp, InkBlack),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("pick_apps_done_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Save selection",
                        tint = InkBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkBlack
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Neo-Pop Vault Cards
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SocialPlatform.entries.forEach { platform ->
                val rule = uiState.ruleFor(platform)
                val todaySeconds = uiState.todaySecondsFor(platform)
                VaultPlatformCard(
                    platform = platform,
                    rule = rule,
                    todaySeconds = todaySeconds,
                    onToggleConnected = { onToggleConnected(platform) },
                    onEditRules = { editingRulePlatform = platform }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Quick Utility Action Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeoStickerCard(
                containerColor = MaterialTheme.colorScheme.surface,
                cornerRadius = 22.dp,
                shadowOffset = 3.dp,
                onClick = { showLimitsSheet = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pick_apps_daily_limits")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ButterYellow)
                            .border(1.2.dp, InkBlack, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Daily Goals",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "set limits",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            NeoStickerCard(
                containerColor = MaterialTheme.colorScheme.surface,
                cornerRadius = 22.dp,
                shadowOffset = 3.dp,
                onClick = { showLinkDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pick_apps_share_links_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MintSoda)
                            .border(1.2.dp, InkBlack, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Open Link",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "clean paste",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(104.dp))
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("Your Clean App Vault", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Connected apps appear on your Feed Deck and open inside ZappFeed's filtered browser — blocking Reels, Shorts, Spotlight, and ads locally with zero Accessibility permissions.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) { Text("Got it") }
            }
        )
    }

    editingRulePlatform?.let { platform ->
        PlatformRulesBottomSheet(
            platform = platform,
            rule = uiState.ruleFor(platform),
            strictModeEnabled = uiState.preferences.strictModeEnabled,
            onRuleUpdated = onUpdateRule,
            onDismiss = { editingRulePlatform = null }
        )
    }

    if (showLimitsSheet) {
        DailyLimitsBottomSheet(
            uiState = uiState,
            onUpdateLimit = onUpdateDailyLimit,
            onDismiss = { showLimitsSheet = false }
        )
    }

    if (showLinkDialog) {
        OpenLinkDialog(
            onOpenLink = { url ->
                if (onOpenLink(url)) showLinkDialog = false
            },
            onDismiss = { showLinkDialog = false }
        )
    }
}

@Composable
private fun VaultPlatformCard(
    platform: SocialPlatform,
    rule: PlatformRuleEntity,
    todaySeconds: Long,
    onToggleConnected: () -> Unit,
    onEditRules: () -> Unit
) {
    val palette = platformPopPalette(platform)
    val limitSeconds = (rule.dailyLimitMinutes * 60).coerceAtLeast(60)
    val usedFraction = (todaySeconds.toFloat() / limitSeconds.toFloat()).coerceIn(0f, 1f)

    NeoStickerCard(
        containerColor = if (rule.isConnected) palette.tintBackground
        else MaterialTheme.colorScheme.surfaceContainer,
        cornerRadius = 24.dp,
        shadowOffset = if (rule.isConnected) 4.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("radial_toggle_${platform.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlatformBadgeIcon(
                    platform = platform,
                    size = 48.dp,
                    elevated = rule.isConnected,
                    dimmed = !rule.isConnected
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = platform.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (rule.isConnected && rule.blockShortForm) {
                            Surface(
                                shape = CircleShape,
                                color = palette.accentColor,
                                border = BorderStroke(1.dp, InkBlack)
                            ) {
                                Text(
                                    text = palette.vibeTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onAccentColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (rule.isConnected) {
                            "${rule.activeRuleCount()} shields active"
                        } else {
                            "muted from Feed Deck"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = rule.isConnected,
                    onCheckedChange = { onToggleConnected() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = InkBlack,
                        checkedTrackColor = AcidVolt,
                        checkedBorderColor = InkBlack,
                        uncheckedThumbColor = PureWhite,
                        uncheckedTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                )
            }

            if (rule.isConnected) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = SleepEvaluator.formatDurationShort(todaySeconds),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "GOAL ${rule.dailyLimitMinutes}M",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.2.dp, InkBlack, CircleShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (todaySeconds == 0L) 0.04f else usedFraction.coerceAtLeast(0.08f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(palette.accentColor)
                            )
                        }
                    }

                    Surface(
                        onClick = onEditRules,
                        shape = CircleShape,
                        color = InkBlack,
                        border = BorderStroke(1.2.dp, InkBlack),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pick_apps_manage_rules_${platform.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Configure ${platform.displayName}",
                                tint = AcidVolt,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Tune",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyLimitsBottomSheet(
    uiState: FocusUiState,
    onUpdateLimit: (SocialPlatform, Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = HyperCobalt
                )
                Text(
                    text = "Daily App Goals",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Text(
                text = "Set your cap for each platform. ZappFeed tracks every session locally.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SocialPlatform.entries.forEach { platform ->
                val rule = uiState.ruleFor(platform)
                val palette = platformPopPalette(platform)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.tintBackground,
                    border = BorderStroke(1.4.dp, InkBlack),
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PlatformBadgeIcon(platform = platform, size = 30.dp)
                                Text(platform.displayName, style = MaterialTheme.typography.titleMedium)
                            }
                            Surface(
                                shape = CircleShape,
                                color = InkBlack
                            ) {
                                Text(
                                    text = "${rule.dailyLimitMinutes}m / day",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AcidVolt,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Slider(
                            value = rule.dailyLimitMinutes.toFloat(),
                            onValueChange = { onUpdateLimit(platform, (it / 5f).roundToInt() * 5) },
                            valueRange = 5f..120f,
                            steps = 22,
                            colors = SliderDefaults.colors(
                                thumbColor = InkBlack,
                                activeTrackColor = palette.accentColor
                            )
                        )
                    }
                }
            }
        }
    }
}
