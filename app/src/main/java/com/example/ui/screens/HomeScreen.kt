package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PlatformRuleEntity
import com.example.domain.SleepEvaluator
import com.example.model.SocialPlatform
import com.example.ui.FocusUiState
import com.example.ui.components.FocusLiteMonogramBadge
import com.example.ui.components.NeoStickerCard
import com.example.ui.components.PlatformBadgeIcon
import com.example.ui.components.PlatformRulesBottomSheet
import com.example.ui.components.StickerTagPill
import com.example.ui.components.StrictHoldUnlockDialog
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.components.platformPopPalette
import com.example.ui.theme.AcidVolt
import com.example.ui.theme.ButterYellow
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.HyperCobaltDeep
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MintSoda
import com.example.ui.theme.PopCoral
import com.example.ui.theme.PureWhite

/**
 * Offline Club — Gen-Z Social Anti-Scroll Feed Deck.
 * Features a Hyper-Cobalt Vibe Check hero card with hard neo-pop shadow,
 * a Stories-style quick-launch tray, and pop-tinted 2x2 platform sticker cards.
 */
@Composable
fun HomeScreen(
    uiState: FocusUiState,
    onPlatformFocused: (SocialPlatform) -> Unit,
    onOpenPlatform: (SocialPlatform) -> Unit,
    onOpenLink: (String) -> Boolean,
    onDismissLinkBanner: () -> Unit,
    onSeeDetails: () -> Unit,
    onUpdateRule: (PlatformRuleEntity) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val connected = uiState.connectedPlatforms
    val activePlatform = uiState.selectedHomePlatform.takeIf { it in connected }
        ?: connected.firstOrNull()
        ?: SocialPlatform.INSTAGRAM
    val activeRule = uiState.ruleFor(activePlatform)
    val totalFilteredToday =
        uiState.todayAdsBlocked + uiState.todaySuggestedBlocked + uiState.todayShortFormBlocked
    val dark = isDarkSurfaceTheme()

    var showRulesSheetFor by remember { mutableStateOf<SocialPlatform?>(null) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var showStrictDialog by remember { mutableStateOf(false) }
    var showStrictUnlockDialog by remember { mutableStateOf(false) }

    var animateHero by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateHero = true }
    val ringSweep by animateFloatAsState(
        targetValue = if (animateHero) uiState.lockedInScorePercent / 100f else 0f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "homeHeroScoreSweep"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .widthIn(max = 600.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Editorial Sticker Header + Lock Toggle Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                FocusLiteMonogramBadge(size = 42.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "ZappFeed",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StickerTagPill(
                            text = "NO REELS",
                            backgroundColor = AcidVolt,
                            contentColor = InkBlack
                        )
                    }
                    Text(
                        text = com.example.domain.LocalAppStrings.current.homeSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = {
                    if (uiState.preferences.strictModeEnabled) {
                        showStrictUnlockDialog = true
                    } else {
                        showStrictDialog = true
                    }
                },
                shape = CircleShape,
                color = if (uiState.preferences.strictModeEnabled) PopCoral else AcidVolt,
                border = BorderStroke(1.6.dp, InkBlack),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("strict_scroll_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.preferences.strictModeEnabled) {
                            Icons.Outlined.Lock
                        } else {
                            Icons.Outlined.LockOpen
                        },
                        contentDescription = "Strict Scroll Lock",
                        tint = if (uiState.preferences.strictModeEnabled) PureWhite else InkBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (uiState.preferences.strictModeEnabled) "Locked" else "Shield",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (uiState.preferences.strictModeEnabled) PureWhite else InkBlack,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Signature Hyper-Cobalt Neo-Pop Hero Vibe Check Card
        NeoStickerCard(
            containerColor = HyperCobalt,
            borderColor = if (dark) AcidVolt.copy(alpha = 0.5f) else InkBlack,
            shadowColor = if (dark) AcidVolt.copy(alpha = 0.35f) else InkBlack,
            cornerRadius = 28.dp,
            shadowOffset = 5.dp,
            borderWidth = 2.dp,
            onClick = onSeeDetails,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_see_details_button")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(HyperCobalt, HyperCobaltDeep),
                            start = Offset(0f, 0f),
                            end = Offset(900f, 520f)
                        )
                    )
            ) {
                // Playful poster grid-dot & starburst accent
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cx = size.width * 0.92f
                    val cy = size.height * 0.12f
                    drawCircle(
                        color = AcidVolt.copy(alpha = 0.16f),
                        radius = size.minDimension * 0.72f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = PureWhite.copy(alpha = 0.14f),
                        radius = size.minDimension * 0.48f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    val dotSpacing = 18.dp.toPx()
                    var y = 14.dp.toPx()
                    while (y < size.height * 0.65f) {
                        var x = size.width * 0.55f
                        while (x < size.width - 10.dp.toPx()) {
                            drawCircle(
                                color = PureWhite.copy(alpha = 0.08f),
                                radius = 1.4.dp.toPx(),
                                center = Offset(x, y)
                            )
                            x += dotSpacing
                        }
                        y += dotSpacing
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = InkBlack.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, AcidVolt.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(AcidVolt)
                                    )
                                    Text(
                                        text = "TODAY · SHIELD ACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AcidVolt
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = SleepEvaluator.formatDurationShort(uiState.todayTotalSeconds),
                                style = MaterialTheme.typography.displayLarge,
                                color = PureWhite,
                                modifier = Modifier.testTag("home_today_duration")
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "mindful time today · tap for insights",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.82f)
                            )
                        }

                        // Acid Volt Radial Locked-In Gauge
                        Box(
                            modifier = Modifier.size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 9.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                drawArc(
                                    color = PureWhite.copy(alpha = 0.18f),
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
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${uiState.lockedInScorePercent}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = "LOCKED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcidVolt
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Playful Sticker Telemetry Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroStickerStat(
                            label = "BLOCKED",
                            value = "$totalFilteredToday",
                            pillColor = AcidVolt,
                            textColor = InkBlack,
                            modifier = Modifier.weight(1f)
                        )
                        HeroStickerStat(
                            label = "LIMIT",
                            value = "${uiState.preferences.dailyGoalMinutes}m",
                            pillColor = PureWhite.copy(alpha = 0.16f),
                            textColor = PureWhite,
                            modifier = Modifier.weight(1f)
                        )
                        HeroStickerStat(
                            label = "APPS",
                            value = "${connected.size}/${SocialPlatform.entries.size}",
                            pillColor = PopCoral,
                            textColor = PureWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Stories-Style Quick Jump Tray (unmistakably social-media native!)
        if (connected.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                connected.forEach { platform ->
                    val isLocked = uiState.sleepStatusFor(platform).isLocked
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onPlatformFocused(platform)
                                onOpenPlatform(platform)
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(52.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PlatformBadgeIcon(
                                platform = platform,
                                size = 48.dp,
                                dimmed = isLocked
                            )
                            if (isLocked) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(PopCoral)
                                        .border(1.2.dp, InkBlack, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = "Sleeping",
                                        tint = PureWhite,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = platform.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Quick Clean-Link Drop Bar
        AnimatedVisibility(visible = !uiState.preferences.linkBannerDismissed) {
            NeoStickerCard(
                containerColor = MaterialTheme.colorScheme.surface,
                cornerRadius = 20.dp,
                shadowOffset = 3.dp,
                onClick = { showLinkDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_link_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ButterYellow)
                            .border(1.2.dp, InkBlack, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = "Open link",
                            tint = InkBlack,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Drop a link · open zero-scroll",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = onDismissLinkBanner) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss link bar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Your Feed Deck",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            StickerTagPill(
                text = "PROTECTED",
                backgroundColor = MintSoda,
                contentColor = InkBlack
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2x2 Neo-Pop Bento Platform Launcher Grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_platform_carousel"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            connected.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { platform ->
                        BentoPlatformCard(
                            platform = platform,
                            rule = uiState.ruleFor(platform),
                            todaySeconds = uiState.todaySecondsFor(platform),
                            isSleepLocked = uiState.sleepStatusFor(platform).isLocked,
                            wakeLabel = uiState.sleepStatusFor(platform).wakeTimeFormatted,
                            onLaunch = {
                                onPlatformFocused(platform)
                                onOpenPlatform(platform)
                            },
                            onOpenRules = {
                                onPlatformFocused(platform)
                                showRulesSheetFor = platform
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Acid Volt Shield Summary Sticker Banner
        NeoStickerCard(
            containerColor = AcidVolt,
            borderColor = InkBlack,
            shadowColor = if (dark) Color(0xFF000000) else InkBlack,
            cornerRadius = 22.dp,
            shadowOffset = 4.dp,
            onClick = { showRulesSheetFor = activePlatform },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_app_settings_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(InkBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = AcidVolt,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${activePlatform.shortFormName} & Ad Shield ON",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeRule.activeRuleCount()} rules on ${activePlatform.displayName} · customize",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkBlack.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Customize rules",
                    tint = InkBlack,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(104.dp))
    }

    showRulesSheetFor?.let { platform ->
        PlatformRulesBottomSheet(
            platform = platform,
            rule = uiState.ruleFor(platform),
            strictModeEnabled = uiState.preferences.strictModeEnabled,
            onRuleUpdated = onUpdateRule,
            onDismiss = { showRulesSheetFor = null }
        )
    }

    if (showLinkDialog) {
        OpenLinkDialog(
            onOpenLink = { url ->
                if (onOpenLink(url)) {
                    showLinkDialog = false
                }
            },
            onDismiss = { showLinkDialog = false }
        )
    }

    if (showStrictDialog) {
        AlertDialog(
            onDismissRequest = { showStrictDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = PopCoral
                )
            },
            title = { Text("Turn on Strict Scroll Lock?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Turning off Reels, Shorts, Spotlight, or Ad blocking will require a 5-second press-and-hold so late-night doomscroll urges don't win.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onToggleStrictMode(true)
                        showStrictDialog = false
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcidVolt,
                        contentColor = InkBlack
                    )
                ) {
                    Text("Lock it in")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStrictDialog = false }) {
                    Text("Not now")
                }
            }
        )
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
}

@Composable
private fun HeroStickerStat(
    label: String,
    value: String,
    pillColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = pillColor,
        border = BorderStroke(1.2.dp, InkBlack.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.78f),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BentoPlatformCard(
    platform: SocialPlatform,
    rule: PlatformRuleEntity,
    todaySeconds: Long,
    isSleepLocked: Boolean,
    wakeLabel: String,
    onLaunch: () -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = platformPopPalette(platform)

    NeoStickerCard(
        containerColor = palette.tintBackground,
        cornerRadius = 24.dp,
        shadowOffset = 4.dp,
        onClick = onLaunch,
        modifier = modifier.testTag("launch_${platform.id}_button")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PlatformBadgeIcon(
                    platform = platform,
                    size = 46.dp,
                    elevated = true
                )
                IconButton(
                    onClick = onOpenRules,
                    modifier = Modifier.testTag("rules_quick_${platform.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Customize ${platform.displayName}",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = platform.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${SleepEvaluator.formatDurationShort(todaySeconds)} today",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = CircleShape,
                color = when {
                    isSleepLocked -> PopCoral
                    rule.blockShortForm -> palette.accentColor
                    else -> MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(1.2.dp, InkBlack)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isSleepLocked) Icons.Rounded.Bedtime else Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = when {
                            isSleepLocked -> PureWhite
                            rule.blockShortForm -> palette.onAccentColor
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isSleepLocked) "UNTIL $wakeLabel"
                        else if (rule.blockShortForm) palette.vibeTag
                        else "OPEN",
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isSleepLocked -> PureWhite
                            rule.blockShortForm -> palette.onAccentColor
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun OpenLinkDialog(
    onOpenLink: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var inputUrl by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Drop a link · Open clean", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Paste any Instagram, YouTube, Snapchat, or X link to view it without Reels, Shorts, or rabbit holes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = inputUrl,
                    onValueChange = { inputUrl = it },
                    placeholder = { Text("https://instagram.com/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_link_input")
                )
                Surface(
                    onClick = {
                        val text = clipboard.getText()?.text
                        if (!text.isNullOrBlank()) {
                            inputUrl = text
                        }
                    },
                    shape = CircleShape,
                    color = ButterYellow,
                    border = BorderStroke(1.2.dp, InkBlack)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste from clipboard",
                            tint = InkBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "Paste clipboard",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkBlack
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onOpenLink(inputUrl) },
                enabled = inputUrl.isNotBlank(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AcidVolt,
                    contentColor = InkBlack
                ),
                modifier = Modifier.testTag("open_link_submit_button")
            ) {
                Text("Open Clean")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
