package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.SocialPlatform
import com.example.ui.theme.AcidVolt
import com.example.ui.theme.AcidVoltSoftDark
import com.example.ui.theme.AcidVoltSoftLight
import com.example.ui.theme.ButterSoftDark
import com.example.ui.theme.ButterSoftLight
import com.example.ui.theme.ButterYellow
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.HyperCobaltSoftDark
import com.example.ui.theme.HyperCobaltSoftLight
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MintSoda
import com.example.ui.theme.MintSodaSoftDark
import com.example.ui.theme.MintSodaSoftLight
import com.example.ui.theme.OledBorder
import com.example.ui.theme.PopCoral
import com.example.ui.theme.PopCoralSoftDark
import com.example.ui.theme.PopCoralSoftLight
import com.example.ui.theme.PureWhite

@Composable
fun isDarkSurfaceTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.35f

/**
 * Signature Gen-Z neo-pop sticker card: crisp ink border + solid hard-offset drop shadow.
 * Automatically switches from black-ink zine shadow (light mode) to subtle neon/dark rim (dark mode).
 */
@Composable
fun NeoStickerCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    shadowColor: Color? = null,
    borderColor: Color? = null,
    cornerRadius: Dp = 24.dp,
    shadowOffset: Dp = 3.dp,
    borderWidth: Dp = 1.3.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = isDarkSurfaceTheme()
    val resolvedBorder = borderColor ?: if (dark) OledBorder else InkBlack.copy(alpha = 0.85f)
    val resolvedShadow = shadowColor ?: if (dark) Color(0xFF000000).copy(alpha = 0.65f) else InkBlack.copy(alpha = 0.88f)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .drawBehind {
                val offsetPx = shadowOffset.toPx()
                val crPx = cornerRadius.toPx()
                drawRoundRect(
                    color = resolvedShadow,
                    topLeft = Offset(offsetPx, offsetPx),
                    size = size,
                    cornerRadius = CornerRadius(crPx, crPx)
                )
            }
            .clip(shape)
            .background(containerColor)
            .border(borderWidth, resolvedBorder, shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        content = content
    )
}

/**
 * Tilted sticker badge pill (e.g., "NO REELS", "LOCKED IN", "ZERO ADS").
 */
@Composable
fun StickerTagPill(
    text: String,
    backgroundColor: Color = AcidVolt,
    contentColor: Color = InkBlack,
    rotationDegrees: Float = 0f,
    withBorder: Boolean = true,
    modifier: Modifier = Modifier
) {
    val dark = isDarkSurfaceTheme()
    Surface(
        shape = CircleShape,
        color = backgroundColor,
        border = if (withBorder) BorderStroke(1.2.dp, if (dark && backgroundColor == InkBlack) OledBorder else InkBlack) else null,
        modifier = modifier.rotate(rotationDegrees)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

data class PlatformPopPalette(
    val tintBackground: Color,
    val accentColor: Color,
    val onAccentColor: Color,
    val vibeTag: String
)

@Composable
fun platformPopPalette(platform: SocialPlatform): PlatformPopPalette {
    val dark = isDarkSurfaceTheme()
    return when (platform) {
        SocialPlatform.INSTAGRAM -> PlatformPopPalette(
            tintBackground = if (dark) PopCoralSoftDark else PopCoralSoftLight,
            accentColor = PopCoral,
            onAccentColor = PureWhite,
            vibeTag = "NO REELS"
        )
        SocialPlatform.YOUTUBE -> PlatformPopPalette(
            tintBackground = if (dark) HyperCobaltSoftDark else HyperCobaltSoftLight,
            accentColor = HyperCobalt,
            onAccentColor = PureWhite,
            vibeTag = "NO SHORTS"
        )
        SocialPlatform.SNAPCHAT -> PlatformPopPalette(
            tintBackground = if (dark) ButterSoftDark else ButterSoftLight,
            accentColor = ButterYellow,
            onAccentColor = InkBlack,
            vibeTag = "NO SPOTLIGHT"
        )
        SocialPlatform.X -> PlatformPopPalette(
            tintBackground = if (dark) MintSodaSoftDark else MintSodaSoftLight,
            accentColor = MintSoda,
            onAccentColor = InkBlack,
            vibeTag = "CLEAN FEED"
        )
    }
}

/**
 * High-contrast sticker button row helper used for primary CTAs.
 */
@Composable
fun NeoStickerPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = AcidVolt,
    contentColor: Color = InkBlack,
    shadowOffset: Dp = 3.dp,
    borderWidth: Dp = 1.6.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    testTag: String? = null,
    content: @Composable () -> Unit
) {
    val dark = isDarkSurfaceTheme()
    val borderCol = if (dark) Color(0xFF000000) else InkBlack
    val shape = CircleShape
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .drawBehind {
                val off = shadowOffset.toPx()
                val cr = size.height / 2f
                drawRoundRect(
                    color = if (dark) Color(0xFF000000) else InkBlack,
                    topLeft = Offset(off, off),
                    size = size,
                    cornerRadius = CornerRadius(cr, cr)
                )
            }
            .clip(shape)
            .background(containerColor)
            .border(borderWidth, borderCol, shape)
            .clickable(onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            content()
        }
    }
}
