package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import kotlin.math.abs
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import java.io.ByteArrayInputStream
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.local.PlatformRuleEntity
import com.example.domain.InstagramFilterEngine
import com.example.domain.InstagramReelGuard
import com.example.domain.InstagramReelOrigin
import com.example.domain.InstagramScriptBuilder
import com.example.domain.PlatformFilterEngine
import com.example.domain.SleepEvaluator
import com.example.domain.SleepLockStatus
import com.example.domain.UrlDecision
import com.example.model.SocialPlatform
import com.example.ui.components.PlatformBadgeIcon
import com.example.ui.components.PlatformRulesBottomSheet
import com.example.ui.components.StrictHoldUnlockDialog
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SocialBrowserScreen(
    platform: SocialPlatform,
    initialUrl: String?,
    rule: PlatformRuleEntity,
    strictModeEnabled: Boolean,
    sleepStatus: SleepLockStatus,
    bypassedSleepOnce: Boolean,
    onBypassSleepOnce: () -> Unit,
    onUpdateRule: (PlatformRuleEntity) -> Unit,
    onRecordSeconds: (Long) -> Unit,
    onRecordBlocked: (String) -> Unit,
    onGrantBonusSeconds: (Long) -> Unit = {},
    onClose: () -> Unit,
    todayPlatformSeconds: Long = 0L,
    todayBonusSeconds: Long = 0L,
    todayTotalSeconds: Long = 0L,
    dailyGoalMinutes: Int = 0
) {
    // If Sleep Mode is actively locking this app, show the calm Sleep Lock interstitial first
    if (sleepStatus.isLocked && !bypassedSleepOnce) {
        SleepLockInterstitial(
            platform = platform,
            sleepStatus = sleepStatus,
            strictModeEnabled = strictModeEnabled,
            onReturnHome = onClose,
            onBypassOnce = onBypassSleepOnce
        )
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val latestRule by rememberUpdatedState(rule)
    val latestOnRecordSeconds by rememberUpdatedState(onRecordSeconds)
    val latestOnRecordBlocked by rememberUpdatedState(onRecordBlocked)
    // Thread-safe mirror so Chromium's IO thread (shouldInterceptRequest) avoids reading Compose state
    val ruleHolder = remember { VolatileRuleHolder(rule) }
    ruleHolder.current = rule

    val instagramGuard = remember(platform) {
        if (platform == SocialPlatform.INSTAGRAM) InstagramReelGuard() else null
    }
    // Thread-safe flag synced from JS & navigation callbacks so native WebView onTouchListener
    // blocks compositor-thread Reels scrolling immediately without impacting normal Home scrolling.
    val singleReelLockHolder = remember(platform) { VolatileBooleanHolder(false) }

    var sessionSeconds by remember { mutableLongStateOf(0L) }
    var unflushedSeconds by remember { mutableLongStateOf(0L) }
    val latestOnGrantBonusSeconds by rememberUpdatedState(onGrantBonusSeconds)
    var localBonusSeconds by remember(platform) { mutableLongStateOf(0L) }
    val extraBonusSeconds = maxOf(todayBonusSeconds, localBonusSeconds)
    var timeLimitLocked by remember(platform) { mutableStateOf(false) }
    var timeLimitReason by remember(platform) { mutableStateOf<String?>(null) }
    var showReelsBlockedOverlay by remember(platform) { mutableStateOf(false) }
    var reelsBlockedReturnUrl by remember(platform) { mutableStateOf<String?>(null) }
    var pageProgress by remember { mutableIntStateOf(15) }
    var isLoading by remember { mutableStateOf(true) }
    var networkErrorMessage by remember { mutableStateOf<String?>(null) }
    var rendererErrorMessage by remember { mutableStateOf<String?>(null) }
    var blockToastText by remember { mutableStateOf<String?>(null) }
    var showRulesSheet by remember { mutableStateOf(false) }
    var isForeground by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewGeneration by remember { mutableIntStateOf(0) }
    var rendererCrashCount by remember { mutableIntStateOf(0) }
    // Keep hardware/Chromium default compositor at startup so WebView video & feed layers never turn black;
    // only fall back to View.LAYER_TYPE_SOFTWARE after an actual renderer crash.
    var useSoftwareLayer by remember { mutableStateOf(false) }
    var lastStableUrl by remember { mutableStateOf<String?>(initialUrl) }

    // Fullscreen custom view state (e.g., YouTube landscape fullscreen video)
    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // On-demand WebRTC camera/mic permission request (for Snapchat Web snaps/calls)
    var pendingWebPermission by remember { mutableStateOf<PermissionRequest?>(null) }
    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val req = pendingWebPermission
        pendingWebPermission = null
        if (req != null) {
            val allGranted = results.values.all { it }
            if (allGranted) {
                req.grant(req.resources)
            } else {
                req.deny()
            }
        }
    }

    // Track activity lifecycle pause/resume accurately
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isForeground = true
                    try {
                        webViewRef?.onResume()
                    } catch (_: Throwable) {}
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isForeground = false
                    try {
                        webViewRef?.onPause()
                    } catch (_: Throwable) {}
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Live session timer + periodic flush to Room database every 5 seconds
    LaunchedEffect(isForeground, timeLimitLocked) {
        while (isForeground && !timeLimitLocked) {
            delay(1000L)
            sessionSeconds++
            unflushedSeconds++
            if (unflushedSeconds >= 5L) {
                latestOnRecordSeconds(unflushedSeconds)
                unflushedSeconds = 0L
            }
        }
        if (unflushedSeconds > 0L) {
            latestOnRecordSeconds(unflushedSeconds)
            unflushedSeconds = 0L
        }
    }

    // Automatic daily time-limit enforcement (per-platform + global daily goal)
    val effectivePlatformSeconds = todayPlatformSeconds + unflushedSeconds
    val effectiveTotalSeconds = todayTotalSeconds + unflushedSeconds
    LaunchedEffect(
        effectivePlatformSeconds,
        effectiveTotalSeconds,
        rule.dailyLimitMinutes,
        dailyGoalMinutes,
        extraBonusSeconds,
        webViewRef
    ) {
        val platformLimitSecs = if (rule.dailyLimitMinutes > 0) rule.dailyLimitMinutes * 60L + extraBonusSeconds else Long.MAX_VALUE
        val globalLimitSecs = if (dailyGoalMinutes > 0) dailyGoalMinutes * 60L + extraBonusSeconds else Long.MAX_VALUE
        val reachedPlatform = rule.dailyLimitMinutes > 0 && effectivePlatformSeconds >= platformLimitSecs
        val reachedGlobal = dailyGoalMinutes > 0 && effectiveTotalSeconds >= globalLimitSecs
        if (reachedPlatform || reachedGlobal) {
            timeLimitReason = if (reachedPlatform) {
                "You reached your ${platform.displayName} daily limit (${rule.dailyLimitMinutes} min)."
            } else {
                "You reached your daily screen time goal (${dailyGoalMinutes} min)."
            }
            if (!timeLimitLocked) {
                timeLimitLocked = true
            }
            webViewRef?.let { safeEvaluateJs(it, PAUSE_ALL_VIDEOS_JS) }
        }
    }

    val dismissReelsBlockedOverlay: () -> Unit = {
        val savedDirect = singleReelLockHolder.lastDirectUrl.takeIf {
            it.isNotBlank() && InstagramFilterEngine.isDirectMessageUrl(it)
        }
        val target = reelsBlockedReturnUrl
            ?.takeIf { it.isNotBlank() && !InstagramFilterEngine.isAnyReelUrl(it) }
            ?: instagramGuard?.revokePermitAndGetReturnUrl()
            ?: savedDirect
            ?: InstagramFilterEngine.defaultHomeUrl(latestRule)
        instagramGuard?.revokePermitAndGetReturnUrl()
        singleReelLockHolder.active = false
        showReelsBlockedOverlay = false
        reelsBlockedReturnUrl = null
        webViewRef?.let { wv ->
            safeEvaluateJs(wv, InstagramScriptBuilder.buildSyncPermitScript(null))
            val cur = wv.url.orEmpty()
            val curIsReel = cur.isNotBlank() && InstagramFilterEngine.isAnyReelUrl(cur)
            if (curIsReel) {
                wv.loadUrl(target)
            } else {
                // Close in-page DM video modal without losing scroll position; fall back to chat reload if stuck
                wv.evaluateJavascript(
                    "(function(){try{if(typeof window.__flIgDismissOverlayDialog==='function'){return String(window.__flIgDismissOverlayDialog());}}catch(e){}return 'false';})();"
                ) { result ->
                    val dismissed = result?.contains("true") == true
                    if (!dismissed) {
                        mainHandler.post {
                            if (webViewRef === wv && !samePageUrl(wv.url, target)) {
                                wv.loadUrl(target)
                            }
                        }
                    }
                }
            }
        }
    }

    // Auto-hide route-blocked toast after 2.6 seconds
    LaunchedEffect(blockToastText) {
        if (blockToastText != null) {
            delay(2600L)
            blockToastText = null
        }
    }

    // Push live rule updates into the active WebView.
    // Instagram uses lightweight config-only updates (no full script re-parse or reload);
    // YouTube/Snapchat/X retain their exact existing injection path.
    LaunchedEffect(rule, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        val script = if (platform == SocialPlatform.INSTAGRAM) {
            InstagramScriptBuilder.buildConfigUpdateScript(rule)
        } else {
            PlatformFilterEngine.buildInjectionScript(platform, rule)
        }
        safeEvaluateJs(wv, script)
    }

    // Clean hardware Back button handling:
    // Reels block overlay -> exit fullscreen -> exit permitted single Instagram Reel back to DM/Story -> WebView back -> close to Home
    BackHandler {
        when {
            showReelsBlockedOverlay -> {
                dismissReelsBlockedOverlay()
            }
            fullscreenView != null -> {
                fullscreenCallback?.onCustomViewHidden()
                fullscreenView = null
                fullscreenCallback = null
            }
            platform == SocialPlatform.INSTAGRAM && instagramGuard?.isViewingPermittedSingleReel() == true -> {
                val returnUrl = instagramGuard.revokePermitAndGetReturnUrl()
                webViewRef?.let { safeEvaluateJs(it, InstagramScriptBuilder.buildSyncPermitScript(null)) }
                if (!returnUrl.isNullOrBlank()) {
                    webViewRef?.loadUrl(returnUrl)
                } else if (webViewRef?.canGoBack() == true) {
                    webViewRef?.goBack()
                } else {
                    onClose()
                }
            }
            webViewRef?.canGoBack() == true -> {
                webViewRef?.goBack()
            }
            else -> onClose()
        }
    }

    // Cleanly dispose WebView & pending Handler callbacks on exit to prevent memory leaks
    DisposableEffect(Unit) {
        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
            instagramGuard?.reset()
            destroyWebViewSafely(webViewRef)
            webViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Minimal Telemetry Bar (inspired by Screenshot 2: "⏱ 0:16 · 0 ads · 0 suggested")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("browser_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to ZappFeed Hub",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Telemetry pill
                Surface(
                    onClick = { showRulesSheet = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.testTag("browser_telemetry_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = SleepEvaluator.formatTimerMmSs(sessionSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            networkErrorMessage = null
                            if (rendererErrorMessage != null || webViewRef == null) {
                                rendererErrorMessage = null
                                rendererCrashCount = 0
                                isLoading = true
                                webViewGeneration++
                            } else {
                                webViewRef?.reload()
                            }
                        },
                        modifier = Modifier.testTag("browser_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reload page",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { showRulesSheet = true },
                        modifier = Modifier.testTag("browser_customize_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Customize ${platform.displayName} blocking",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Embedded Custom Filtered Android WebView
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                key(webViewGeneration) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("social_webview"),
                    factory = { ctx ->
                        val touchSlopPx = ViewConfiguration.get(ctx).scaledTouchSlop.coerceAtLeast(18)
                        var downX = 0f
                        var downY = 0f
                        var triggeredSwipe = false

                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )

                            setBackgroundColor(android.graphics.Color.WHITE)

                            // Only switch to software layer after an actual renderer crash fallback
                            if (useSoftwareLayer) {
                                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                setRendererPriorityPolicy(
                                    WebView.RENDERER_PRIORITY_IMPORTANT,
                                    true
                                )
                            }

                            // Native touch intercept: blocks Chromium compositor-thread vertical swipes
                            // while viewing a single Instagram Reel (/reel/, /reels/, or JS-detected DM modal video).
                            if (platform == SocialPlatform.INSTAGRAM) {
                                setOnTouchListener { view, event ->
                                    // Swallow the remainder of an already-blocked swipe gesture so it never leaks to compositor
                                    if (triggeredSwipe) {
                                        if (event.actionMasked == MotionEvent.ACTION_UP ||
                                            event.actionMasked == MotionEvent.ACTION_CANCEL
                                        ) {
                                            triggeredSwipe = false
                                        }
                                        return@setOnTouchListener true
                                    }
                                    val wv = view as? WebView
                                    val curUrl = wv?.url.orEmpty()
                                    val onReelUrl = curUrl.isNotBlank() && InstagramFilterEngine.isAnyReelUrl(curUrl)
                                    val lockActive = singleReelLockHolder.active || onReelUrl
                                    if (!lockActive || !latestRule.blockShortForm) {
                                        return@setOnTouchListener false
                                    }
                                    when (event.actionMasked) {
                                        MotionEvent.ACTION_DOWN -> {
                                            downX = event.x
                                            downY = event.y
                                            triggeredSwipe = false
                                            false
                                        }
                                        MotionEvent.ACTION_MOVE -> {
                                            val dy = abs(event.y - downY)
                                            val dx = abs(event.x - downX)
                                            if (dy > touchSlopPx && dy > dx * 1.1f) {
                                                triggeredSwipe = true
                                                wv?.let { safeEvaluateJs(it, PAUSE_ALL_VIDEOS_JS) }
                                                val ret = instagramGuard?.revokePermitAndGetReturnUrl()
                                                    ?: singleReelLockHolder.returnUrl.takeIf {
                                                        it.isNotBlank() && !InstagramFilterEngine.isAnyReelUrl(it)
                                                    }
                                                    ?: singleReelLockHolder.lastDirectUrl.takeIf {
                                                        it.isNotBlank() && InstagramFilterEngine.isDirectMessageUrl(it)
                                                    }
                                                    ?: if (curUrl.contains("/direct/", ignoreCase = true)) {
                                                        curUrl
                                                    } else {
                                                        InstagramFilterEngine.defaultHomeUrl(latestRule)
                                                    }
                                                singleReelLockHolder.active = false
                                                mainHandler.post {
                                                    reelsBlockedReturnUrl = ret
                                                    showReelsBlockedOverlay = true
                                                    latestOnRecordBlocked("shortform")
                                                    webViewRef?.let { activeWv ->
                                                        safeEvaluateJs(activeWv, PAUSE_ALL_VIDEOS_JS)
                                                        val activeUrl = activeWv.url.orEmpty()
                                                        if (activeUrl.isNotBlank() && InstagramFilterEngine.isAnyReelUrl(activeUrl)) {
                                                            activeWv.loadUrl(ret)
                                                        }
                                                    }
                                                }
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                        else -> false
                                    }
                                }
                            }

                            val cookieManager = CookieManager.getInstance()
                            cookieManager.setAcceptCookie(true)
                            // Required for Meta/Google/Snap cross-domain OAuth sign-in inside WebView
                            cookieManager.setAcceptThirdPartyCookies(this, true)

                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                allowFileAccess = false
                                allowContentAccess = false
                                javaScriptCanOpenWindowsAutomatically = false
                                // Mobile-first sites like Instagram scroll cleaner without overview/zoom jitter
                                val isInstagram = platform == SocialPlatform.INSTAGRAM
                                loadWithOverviewMode = !isInstagram
                                useWideViewPort = true
                                setSupportZoom(!isInstagram)
                                builtInZoomControls = !isInstagram
                                displayZoomControls = false
                                offscreenPreRaster = false
                                cacheMode = WebSettings.LOAD_DEFAULT
                                setNeedInitialFocus(false)
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                userAgentString = PlatformFilterEngine.userAgentFor(platform)
                            }

                            // Bridge for JS -> Kotlin telemetry, route toasts, and Instagram DM/Story single-Reel permits
                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun onBlocked(type: String) {
                                        mainHandler.post {
                                            latestOnRecordBlocked(type)
                                        }
                                    }

                                    @JavascriptInterface
                                    fun onRouteBlocked(message: String) {
                                        mainHandler.post {
                                            blockToastText = message
                                            latestOnRecordBlocked("shortform")
                                        }
                                    }

                                    @JavascriptInterface
                                    fun requestScopedReelPermit(
                                        origin: String,
                                        shortcode: String,
                                        returnUrl: String
                                    ) {
                                        if (platform != SocialPlatform.INSTAGRAM) return
                                        val parsedOrigin = when (origin.lowercase()) {
                                            "direct" -> InstagramReelOrigin.DIRECT_MESSAGE
                                            "story" -> InstagramReelOrigin.STORY
                                            else -> InstagramReelOrigin.NONE
                                        }
                                        instagramGuard?.grantScopedPermit(
                                            origin = parsedOrigin,
                                            shortcode = shortcode,
                                            returnUrl = returnUrl,
                                            rule = latestRule
                                        )
                                    }

                                    @JavascriptInterface
                                    fun setSingleReelActive(active: Boolean, returnUrl: String) {
                                        if (platform != SocialPlatform.INSTAGRAM) return
                                        singleReelLockHolder.active = active
                                        if (returnUrl.isNotBlank() && !InstagramFilterEngine.isAnyReelUrl(returnUrl)) {
                                            singleReelLockHolder.returnUrl = returnUrl
                                        }
                                    }

                                    @JavascriptInterface
                                    fun onReelsBlockedOverlay(reason: String, returnUrl: String) {
                                        if (platform != SocialPlatform.INSTAGRAM) return
                                        val wasReelLocked = singleReelLockHolder.active
                                        mainHandler.post {
                                            val curUrl = webViewRef?.url.orEmpty()
                                            val onHomeFeed = curUrl.equals("https://www.instagram.com/", ignoreCase = true) ||
                                                curUrl.equals("https://www.instagram.com", ignoreCase = true) ||
                                                curUrl.startsWith("https://www.instagram.com/?", ignoreCase = true)
                                            // Never let a stray JS callback paint the black block screen over Home feed
                                            if (onHomeFeed && !wasReelLocked && reason != "reels_feed" && reason != "next_reel") {
                                                return@post
                                            }
                                            singleReelLockHolder.active = false
                                            val fallback = instagramGuard?.revokePermitAndGetReturnUrl()
                                                ?: singleReelLockHolder.returnUrl.takeIf {
                                                    it.isNotBlank() && !InstagramFilterEngine.isAnyReelUrl(it)
                                                }
                                                ?: singleReelLockHolder.lastDirectUrl.takeIf {
                                                    it.isNotBlank() && InstagramFilterEngine.isDirectMessageUrl(it)
                                                }
                                                ?: InstagramFilterEngine.defaultHomeUrl(latestRule)
                                            val safeTarget = returnUrl
                                                .takeIf { it.isNotBlank() && !InstagramFilterEngine.isAnyReelUrl(it) }
                                                ?: fallback
                                            reelsBlockedReturnUrl = safeTarget
                                            showReelsBlockedOverlay = true
                                            latestOnRecordBlocked("shortform")
                                            webViewRef?.let { wv ->
                                                safeEvaluateJs(wv, PAUSE_ALL_VIDEOS_JS)
                                                if (curUrl.isNotBlank() && InstagramFilterEngine.isAnyReelUrl(curUrl)) {
                                                    wv.loadUrl(safeTarget)
                                                }
                                            }
                                        }
                                    }

                                    @JavascriptInterface
                                    fun exitScopedReel() {
                                        if (platform != SocialPlatform.INSTAGRAM) return
                                        singleReelLockHolder.active = false
                                        mainHandler.post {
                                            val target = instagramGuard?.revokePermitAndGetReturnUrl()
                                                ?: InstagramFilterEngine.defaultHomeUrl(latestRule)
                                            webViewRef?.loadUrl(target)
                                        }
                                    }
                                },
                                "ZappFeedBridge"
                            )

                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView,
                                    request: WebResourceRequest
                                ): WebResourceResponse? {
                                    // STRICTLY INSTAGRAM ONLY: YouTube network traffic is never intercepted here.
                                    if (platform != SocialPlatform.INSTAGRAM) {
                                        return super.shouldInterceptRequest(view, request)
                                    }
                                    val reqUrl = request.url?.toString().orEmpty()
                                    if (InstagramFilterEngine.shouldBlockNetworkRequest(
                                            rawUrl = reqUrl,
                                            isForMainFrame = request.isForMainFrame,
                                            rule = ruleHolder.current
                                        )
                                    ) {
                                        val isApiJson = reqUrl.contains("/api/v1/") ||
                                            reqUrl.contains("/logging_client_events")
                                        val body = if (isApiJson) "{}" else ""
                                        val mime = if (isApiJson) "application/json" else "text/plain"
                                        val origin = request.requestHeaders?.get("Origin")
                                            ?: request.requestHeaders?.get("origin")
                                        val headers = if (!origin.isNullOrBlank()) {
                                            mapOf(
                                                "Access-Control-Allow-Origin" to origin,
                                                "Access-Control-Allow-Credentials" to "true"
                                            )
                                        } else {
                                            emptyMap()
                                        }
                                        return WebResourceResponse(
                                            mime,
                                            "utf-8",
                                            200,
                                            "OK",
                                            headers,
                                            ByteArrayInputStream(body.toByteArray(Charsets.UTF_8))
                                        )
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView,
                                    request: WebResourceRequest
                                ): Boolean {
                                    if (view !== webViewRef) return true
                                    val url = request.url.toString()
                                    val scheme = request.url?.scheme?.lowercase().orEmpty()
                                    // Security: open non-platform external links in system browser so ZappFeedBridge is never exposed
                                    if (scheme != "http" && scheme != "https") {
                                        return true
                                    }
                                    if (request.isForMainFrame && !platform.isAllowedWebHost(url)) {
                                        try {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        } catch (_: Throwable) {}
                                        return true
                                    }
                                    val decision = if (platform == SocialPlatform.INSTAGRAM) {
                                        InstagramFilterEngine.evaluateUrl(url, latestRule, instagramGuard)
                                    } else {
                                        PlatformFilterEngine.evaluateUrl(platform, url, latestRule)
                                    }
                                    return when (decision) {
                                        is UrlDecision.Allow -> {
                                            if (platform == SocialPlatform.INSTAGRAM) {
                                                val permit = instagramGuard?.currentPermit()
                                                if (permit != null && InstagramFilterEngine.extractReelShortcode(url) != null) {
                                                    singleReelLockHolder.active = true
                                                    singleReelLockHolder.returnUrl = permit.returnUrl
                                                }
                                            }
                                            false
                                        }
                                        is UrlDecision.Redirect -> {
                                            blockToastText = decision.toastMessage
                                            latestOnRecordBlocked(decision.blockType)
                                            view.loadUrl(decision.targetUrl)
                                            true
                                        }
                                        is UrlDecision.BlockAndGoHome -> {
                                            singleReelLockHolder.active = false
                                            if (platform == SocialPlatform.INSTAGRAM &&
                                                decision.toastMessage.contains("Single shared Reel", ignoreCase = true)
                                            ) {
                                                reelsBlockedReturnUrl = decision.homeUrl
                                                showReelsBlockedOverlay = true
                                                safeEvaluateJs(view, PAUSE_ALL_VIDEOS_JS)
                                            } else {
                                                blockToastText = decision.toastMessage
                                            }
                                            latestOnRecordBlocked(decision.blockType)
                                            if (!samePageUrl(view.url, decision.homeUrl)) {
                                                view.loadUrl(decision.homeUrl)
                                            }
                                            true
                                        }
                                    }
                                }

                                override fun onPageStarted(
                                    view: WebView,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    if (view !== webViewRef) return
                                    isLoading = true
                                    networkErrorMessage = null
                                    if (!url.isNullOrBlank() && url.startsWith("http")) {
                                        lastStableUrl = url
                                    }
                                    val script = PlatformFilterEngine.buildInjectionScript(
                                        platform,
                                        latestRule
                                    )
                                    safeEvaluateJs(view, script)
                                    if (platform == SocialPlatform.INSTAGRAM && !url.isNullOrBlank()) {
                                        if (InstagramFilterEngine.isDirectMessageUrl(url)) {
                                            singleReelLockHolder.lastDirectUrl = url
                                        }
                                        instagramGuard?.onVisitedUrl(url)
                                        val permit = instagramGuard?.currentPermit()
                                        singleReelLockHolder.active = permit != null
                                        if (permit != null) {
                                            singleReelLockHolder.returnUrl = permit.returnUrl
                                        }
                                        safeEvaluateJs(
                                            view,
                                            InstagramScriptBuilder.buildSyncPermitScript(permit)
                                        )
                                    }
                                }

                                override fun onPageCommitVisible(view: WebView, url: String?) {
                                    super.onPageCommitVisible(view, url)
                                    if (view !== webViewRef) return
                                    if (platform == SocialPlatform.INSTAGRAM) {
                                        // Idempotent sync only; avoids full re-parsing on every paint commit
                                        safeEvaluateJs(
                                            view,
                                            InstagramScriptBuilder.buildSyncPermitScript(instagramGuard?.currentPermit())
                                        )
                                    } else {
                                        val script = PlatformFilterEngine.buildInjectionScript(
                                            platform,
                                            latestRule
                                        )
                                        safeEvaluateJs(view, script)
                                    }
                                }

                                override fun onPageFinished(view: WebView, url: String?) {
                                    if (view !== webViewRef) return
                                    isLoading = false
                                    if (platform == SocialPlatform.INSTAGRAM) {
                                        // Ensure engine is mounted if onPageStarted ran before documentElement existed
                                        safeEvaluateJs(
                                            view,
                                            InstagramScriptBuilder.buildBootstrapScript(latestRule)
                                        )
                                        safeEvaluateJs(
                                            view,
                                            InstagramScriptBuilder.buildSyncPermitScript(instagramGuard?.currentPermit())
                                        )
                                    } else {
                                        val script = PlatformFilterEngine.buildInjectionScript(
                                            platform,
                                            latestRule
                                        )
                                        safeEvaluateJs(view, script)
                                    }
                                    CookieManager.getInstance().flush()
                                }

                                override fun doUpdateVisitedHistory(
                                    view: WebView,
                                    url: String?,
                                    isReload: Boolean
                                ) {
                                    super.doUpdateVisitedHistory(view, url, isReload)
                                    if (view !== webViewRef) return
                                    if (url.isNullOrBlank()) return
                                    if (url.startsWith("http")) {
                                        lastStableUrl = url
                                    }

                                    val decision = if (platform == SocialPlatform.INSTAGRAM) {
                                        InstagramFilterEngine.evaluateUrl(url, latestRule, instagramGuard)
                                    } else {
                                        PlatformFilterEngine.evaluateUrl(platform, url, latestRule)
                                    }

                                    when (decision) {
                                        is UrlDecision.Allow -> {
                                            if (platform == SocialPlatform.INSTAGRAM) {
                                                instagramGuard?.onVisitedUrl(url)
                                                val permit = instagramGuard?.currentPermit()
                                                val isDmUrl = InstagramFilterEngine.isDirectMessageUrl(url)
                                                if (isDmUrl) {
                                                    singleReelLockHolder.lastDirectUrl = url
                                                }
                                                if (permit != null) {
                                                    singleReelLockHolder.active = true
                                                    singleReelLockHolder.returnUrl = permit.returnUrl
                                                } else if (!isDmUrl) {
                                                    singleReelLockHolder.active = false
                                                }
                                                safeEvaluateJs(
                                                    view,
                                                    InstagramScriptBuilder.buildSyncPermitScript(permit)
                                                )
                                            } else {
                                                val script = PlatformFilterEngine.buildInjectionScript(
                                                    platform,
                                                    latestRule
                                                )
                                                safeEvaluateJs(view, script)
                                            }
                                        }
                                        is UrlDecision.Redirect -> {
                                            blockToastText = decision.toastMessage
                                            latestOnRecordBlocked(decision.blockType)
                                            view.loadUrl(decision.targetUrl)
                                        }
                                        is UrlDecision.BlockAndGoHome -> {
                                            singleReelLockHolder.active = false
                                            if (platform == SocialPlatform.INSTAGRAM &&
                                                decision.toastMessage.contains("Single shared Reel", ignoreCase = true)
                                            ) {
                                                reelsBlockedReturnUrl = decision.homeUrl
                                                showReelsBlockedOverlay = true
                                                safeEvaluateJs(view, PAUSE_ALL_VIDEOS_JS)
                                            } else {
                                                blockToastText = decision.toastMessage
                                            }
                                            latestOnRecordBlocked(decision.blockType)
                                            // Avoid resetting scroll position if already on target URL
                                            if (!samePageUrl(view.url, decision.homeUrl)) {
                                                view.loadUrl(decision.homeUrl)
                                            }
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView,
                                    request: WebResourceRequest,
                                    error: WebResourceError
                                ) {
                                    super.onReceivedError(view, request, error)
                                    if (view !== webViewRef) return
                                    if (request.isForMainFrame) {
                                        isLoading = false
                                        networkErrorMessage = "Unable to reach ${platform.displayName}. Check your internet connection and tap Retry."
                                    }
                                }

                                override fun onRenderProcessGone(
                                    view: WebView,
                                    detail: RenderProcessGoneDetail
                                ): Boolean {
                                    val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        detail.didCrash()
                                    } else {
                                        true
                                    }
                                    Log.w(
                                        "SocialBrowserScreen",
                                        "WebView renderer gone for ${platform.id} (didCrash=$didCrash)"
                                    )
                                    if (view === webViewRef) {
                                        webViewRef = null
                                    }
                                    fullscreenView = null
                                    fullscreenCallback = null
                                    destroyWebViewSafely(view)

                                    mainHandler.post {
                                        if (rendererCrashCount < 2) {
                                            rendererCrashCount++
                                            // Keep normal compositor on the first recovery so WebView doesn't turn black;
                                            // only fall back to software layer if a second real crash occurs.
                                            if (didCrash && rendererCrashCount >= 2) {
                                                useSoftwareLayer = true
                                            }
                                            networkErrorMessage = null
                                            rendererErrorMessage = null
                                            isLoading = true
                                            webViewGeneration++
                                        } else {
                                            isLoading = false
                                            rendererErrorMessage = "${platform.displayName} stopped unexpectedly in the browser engine. Tap Retry to reopen your page."
                                        }
                                    }
                                    // Return true so Android does NOT kill the ZappFeed host process
                                    return true
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                    if (consoleMessage?.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                        Log.w(
                                            "SocialBrowserScreen",
                                            "[${platform.id}] JS error at ${consoleMessage.sourceId()}:${consoleMessage.lineNumber()}: ${consoleMessage.message()}"
                                        )
                                    }
                                    return super.onConsoleMessage(consoleMessage)
                                }

                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    if (view !== webViewRef) return
                                    pageProgress = newProgress
                                    isLoading = newProgress < 96
                                }

                                override fun onShowCustomView(
                                    view: View?,
                                    callback: CustomViewCallback?
                                ) {
                                    fullscreenView = view
                                    fullscreenCallback = callback
                                }

                                override fun onHideCustomView() {
                                    fullscreenView = null
                                    fullscreenCallback?.onCustomViewHidden()
                                    fullscreenCallback = null
                                }

                                override fun onPermissionRequest(request: PermissionRequest?) {
                                    val req = request ?: return
                                    val originUrl = req.origin?.toString().orEmpty()
                                    // Security: only trust camera/mic requests from the active platform's primary origin
                                    if (!platform.isPrimaryOrigin(originUrl)) {
                                        req.deny()
                                        return
                                    }
                                    val needed = mutableListOf<String>()
                                    val allowedResources = mutableListOf<String>()
                                    if (req.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) {
                                        needed += Manifest.permission.CAMERA
                                        allowedResources += PermissionRequest.RESOURCE_VIDEO_CAPTURE
                                    }
                                    if (req.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) {
                                        needed += Manifest.permission.RECORD_AUDIO
                                        allowedResources += PermissionRequest.RESOURCE_AUDIO_CAPTURE
                                    }
                                    // Deny unknown/non-media browser permissions (e.g., MIDI, DRM) instead of blindly granting
                                    if (needed.isEmpty() || allowedResources.size != req.resources.size) {
                                        req.deny()
                                    } else {
                                        pendingWebPermission = req
                                        mediaPermissionLauncher.launch(needed.toTypedArray())
                                    }
                                }
                            }

                            webViewRef = this
                            val candidateUrl = lastStableUrl ?: initialUrl
                            val resolvedStartUrl = PlatformFilterEngine.startUrlFor(
                                platform = platform,
                                rule = latestRule,
                                customUrl = candidateUrl
                            )
                            if (platform == SocialPlatform.INSTAGRAM &&
                                !candidateUrl.isNullOrBlank() &&
                                InstagramFilterEngine.isAnyReelUrl(candidateUrl) &&
                                latestRule.blockShortForm
                            ) {
                                blockToastText = "Reels blocked by ZappFeed"
                                latestOnRecordBlocked("shortform")
                            }
                            loadUrl(resolvedStartUrl)
                        }
                    }
                )
                }

                // Overlay progress bar inside Box so WebView never resizes/jumps during lazy scroll loads
                if (isLoading) {
                    LinearProgressIndicator(
                        progress = { (pageProgress / 100f).coerceIn(0.08f, 1f) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent
                    )
                }

                // Calm offline / main-frame error or repeated renderer-crash recovery card with Retry
                val recoveryMessage = rendererErrorMessage ?: networkErrorMessage
                recoveryMessage?.let { errorText ->
                    val isRendererRecovery = rendererErrorMessage != null
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isRendererRecovery) Icons.Outlined.Refresh else Icons.Rounded.CloudOff,
                            contentDescription = if (isRendererRecovery) "Browser recovery needed" else "Connection unavailable",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isRendererRecovery) "Page paused safely" else "You're offline",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = {
                                networkErrorMessage = null
                                rendererErrorMessage = null
                                isLoading = true
                                if (isRendererRecovery || webViewRef == null) {
                                    rendererCrashCount = 0
                                    webViewGeneration++
                                } else {
                                    webViewRef?.reload()
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("browser_retry_button")
                        ) {
                            Text(
                                text = "Retry",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Subtle floating FocusLite pill toast when a Short/Reel/Spotlight route is intercepted
                androidx.compose.animation.AnimatedVisibility(
                    visible = blockToastText != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = blockToastText.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen video container (YouTube landscape player)
        fullscreenView?.let { custom ->
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color.Black),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        (custom.parent as? ViewGroup)?.removeView(custom)
                        addView(
                            custom,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            )
        }
        // Pure-black full-screen overlay when user tries to scroll past a friend-sent DM/Story Reel
        if (showReelsBlockedOverlay) {
            ReelsBlockedFullScreenOverlay(
                returnToMessages = reelsBlockedReturnUrl?.contains("/direct/") == true,
                onGoBack = dismissReelsBlockedOverlay
            )
        }
    }

    if (showRulesSheet) {
        PlatformRulesBottomSheet(
            platform = platform,
            rule = rule,
            strictModeEnabled = strictModeEnabled,
            onRuleUpdated = onUpdateRule,
            onDismiss = { showRulesSheet = false }
        )
    }

    if (timeLimitLocked) {
        DailyTimeOverDialog(
            platform = platform,
            message = timeLimitReason ?: "You reached your daily limit for ${platform.displayName}.",
            canExtendOnce = !strictModeEnabled && extraBonusSeconds == 0L,
            onExtendOnce = {
                localBonusSeconds += 300L
                latestOnGrantBonusSeconds(300L)
                timeLimitLocked = false
            },
            onCloseApp = onClose
        )
    }
}

@Composable
private fun SleepLockInterstitial(
    platform: SocialPlatform,
    sleepStatus: SleepLockStatus,
    strictModeEnabled: Boolean,
    onReturnHome: () -> Unit,
    onBypassOnce: () -> Unit
) {
    BackHandler(onBack = onReturnHome)
    var showBypassHold by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_sleep_serenity_1797267122401),
            contentDescription = "Serene Sleep Mode moon illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(36.dp))
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlatformBadgeIcon(platform = platform, size = 26.dp)
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = if (sleepStatus.isInBufferWindow) "Wind-Down Buffer Active" else "Sleep Mode is Active",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "${platform.displayName} is resting until ${sleepStatus.wakeTimeFormatted} (${sleepStatus.remainingDurationFormatted} remaining). Give your mind a quiet night.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onReturnHome,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("sleep_lock_return_home")
        ) {
            Text(
                text = "Return to ZappFeed",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        if (!strictModeEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(
                onClick = { showBypassHold = true },
                modifier = Modifier.testTag("sleep_lock_emergency_bypass")
            ) {
                Text(
                    text = "Need urgent access? Hold to open once",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showBypassHold) {
        StrictHoldUnlockDialog(
            actionLabel = "open ${platform.displayName} during Sleep Mode",
            holdSeconds = 5,
            onUnlocked = {
                showBypassHold = false
                onBypassOnce()
            },
            onDismiss = { showBypassHold = false }
        )
    }
}

@Composable
private fun ReelsBlockedFullScreenOverlay(
    returnToMessages: Boolean,
    onGoBack: () -> Unit
) {
    val noRipple = remember { MutableInteractionSource() }
    val latestOnGoBack by rememberUpdatedState(onGoBack)
    var secondsLeft by remember { mutableIntStateOf(2) }

    LaunchedEffect(Unit) {
        delay(1000L)
        secondsLeft = 1
        delay(1000L)
        latestOnGoBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = noRipple,
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("reels_blocked_overlay")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Reels Are Blocked\nBy ZappFeed",
                color = Color.White,
                fontSize = 27.sp,
                lineHeight = 35.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (returnToMessages) "Returning to chat in ${secondsLeft}s…" else "Returning in ${secondsLeft}s…",
                color = Color.White.copy(alpha = 0.62f),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(40.dp))

            ZappFeedBlockedMark(
                modifier = Modifier.size(88.dp)
            )
        }

        OutlinedButton(
            onClick = onGoBack,
            shape = CircleShape,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 44.dp)
                .height(48.dp)
                .testTag("reels_blocked_back_button")
        ) {
            Text(
                text = if (returnToMessages) "Back to messages" else "Go back",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

/**
 * Clean pure-white geometric ZappFeed 'Z' mark with a diagonal pause-cut gap,
 * crafted to echo the stark monochrome look on the Reels blocked screen.
 */
@Composable
private fun ZappFeedBlockedMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Upper bar + top diagonal wedge (y: 0.15..0.46)
        val topHalf = Path().apply {
            moveTo(w * 0.14f, h * 0.15f)
            lineTo(w * 0.86f, h * 0.15f)
            lineTo(w * 0.86f, h * 0.29f)
            lineTo(w * 0.64f, h * 0.46f)
            lineTo(w * 0.40f, h * 0.46f)
            lineTo(w * 0.62f, h * 0.29f)
            lineTo(w * 0.14f, h * 0.29f)
            close()
        }
        drawPath(path = topHalf, color = Color.White)

        // Lower diagonal wedge + bottom bar (y: 0.54..0.85), clean 8% horizontal pause-cut
        val bottomHalf = Path().apply {
            moveTo(w * 0.36f, h * 0.54f)
            lineTo(w * 0.60f, h * 0.54f)
            lineTo(w * 0.38f, h * 0.71f)
            lineTo(w * 0.86f, h * 0.71f)
            lineTo(w * 0.86f, h * 0.85f)
            lineTo(w * 0.14f, h * 0.85f)
            lineTo(w * 0.14f, h * 0.71f)
            close()
        }
        drawPath(path = bottomHalf, color = Color.White)
    }
}

@Composable
private fun DailyTimeOverDialog(
    platform: SocialPlatform,
    message: String,
    canExtendOnce: Boolean,
    onExtendOnce: () -> Unit,
    onCloseApp: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        icon = {
            Icon(
                imageVector = Icons.Outlined.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Today's time is over",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = "$message Take a break and come back tomorrow.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onCloseApp,
                shape = CircleShape,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("time_limit_close_button")
            ) {
                Text(text = "Close ${platform.displayName}")
            }
        },
        dismissButton = if (canExtendOnce) {
            {
                TextButton(
                    onClick = onExtendOnce,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("time_limit_extend_button")
                ) {
                    Text(text = "+5 min once")
                }
            }
        } else null
    )
}

private const val PAUSE_ALL_VIDEOS_JS =
    "(function(){try{var v=document.querySelectorAll('video');for(var i=0;i<v.length;i++){try{v[i].pause();v[i].muted=true;}catch(e){}}}catch(e){}})();"

private class VolatileRuleHolder(initial: PlatformRuleEntity) {
    @Volatile
    var current: PlatformRuleEntity = initial
}

private class VolatileBooleanHolder(initial: Boolean) {
    @Volatile
    var active: Boolean = initial

    @Volatile
    var returnUrl: String = ""

    @Volatile
    var lastDirectUrl: String = ""
}

private fun samePageUrl(a: String?, b: String?): Boolean {
    if (a.isNullOrBlank() || b.isNullOrBlank()) return false
    return a.trimEnd('/').equals(b.trimEnd('/'), ignoreCase = true)
}

private fun safeEvaluateJs(view: WebView, script: String) {
    try {
        view.evaluateJavascript(script, null)
    } catch (_: Throwable) {}
}

private fun destroyWebViewSafely(view: WebView?) {
    if (view == null) return
    try {
        view.setOnTouchListener(null)
    } catch (_: Throwable) {}
    try {
        view.clearAnimation()
    } catch (_: Throwable) {}
    try {
        view.stopLoading()
    } catch (_: Throwable) {}
    try {
        view.removeJavascriptInterface("ZappFeedBridge")
    } catch (_: Throwable) {}
    try {
        view.removeAllViews()
    } catch (_: Throwable) {}
    try {
        (view.parent as? ViewGroup)?.removeView(view)
    } catch (_: Throwable) {}
    try {
        view.destroy()
    } catch (_: Throwable) {}
}
