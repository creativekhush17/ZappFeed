package com.example.domain

import com.example.data.local.PlatformRuleEntity
import com.example.model.SocialPlatform

sealed interface UrlDecision {
    data object Allow : UrlDecision
    data class Redirect(
        val targetUrl: String,
        val toastMessage: String,
        val blockType: String
    ) : UrlDecision

    data class BlockAndGoHome(
        val homeUrl: String,
        val toastMessage: String,
        val blockType: String
    ) : UrlDecision
}

/**
 * URL policy & lightweight rAF-batched DOM/CSS injection engine for YouTube, Snapchat, and X.
 * Instagram uses its own completely isolated engine (InstagramFilterEngine + InstagramScriptBuilder).
 */
object PlatformFilterEngine {

    private const val MOBILE_CHROME_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36"

    private const val DESKTOP_CHROME_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    fun userAgentFor(platform: SocialPlatform): String =
        if (platform.requiresDesktopUserAgent) DESKTOP_CHROME_UA else MOBILE_CHROME_UA

    fun startUrlFor(platform: SocialPlatform, rule: PlatformRuleEntity, customUrl: String? = null): String {
        if (platform == SocialPlatform.INSTAGRAM) {
            return InstagramFilterEngine.startUrlFor(rule, customUrl)
        }
        if (!customUrl.isNullOrBlank()) {
            val normalized = normalizeUrl(customUrl)
            val decision = evaluateUrl(platform, normalized, rule)
            return when (decision) {
                is UrlDecision.Allow -> normalized
                is UrlDecision.Redirect -> decision.targetUrl
                is UrlDecision.BlockAndGoHome -> decision.homeUrl
            }
        }
        return platform.baseUrl
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun evaluateUrl(
        platform: SocialPlatform,
        rawUrl: String,
        rule: PlatformRuleEntity
    ): UrlDecision {
        val url = rawUrl.lowercase()
        return when (platform) {
            SocialPlatform.INSTAGRAM -> InstagramFilterEngine.evaluateUrl(rawUrl, rule)

            SocialPlatform.YOUTUBE -> {
                if (rule.blockShortForm && url.contains("/shorts")) {
                    val shortsId = Regex("""/shorts/([A-Za-z0-9_-]+)""").find(rawUrl)?.groupValues?.getOrNull(1)
                    if (rule.extraSettingEnabled && !shortsId.isNullOrBlank()) {
                        UrlDecision.Redirect(
                            targetUrl = "https://m.youtube.com/watch?v=$shortsId",
                            toastMessage = "Opened Short as normal video",
                            blockType = "shortform"
                        )
                    } else {
                        UrlDecision.BlockAndGoHome(
                            homeUrl = "https://m.youtube.com/",
                            toastMessage = "Shorts blocked by ZappFeed",
                            blockType = "shortform"
                        )
                    }
                } else {
                    UrlDecision.Allow
                }
            }

            SocialPlatform.SNAPCHAT -> {
                if (rule.blockShortForm && url.contains("/spotlight")) {
                    UrlDecision.BlockAndGoHome(
                        homeUrl = "https://web.snapchat.com/",
                        toastMessage = "Spotlight blocked by ZappFeed",
                        blockType = "shortform"
                    )
                } else if (rule.blockExploreOrSearch && url.contains("/discover")) {
                    UrlDecision.BlockAndGoHome(
                        homeUrl = "https://web.snapchat.com/",
                        toastMessage = "Discover blocked by ZappFeed",
                        blockType = "shortform"
                    )
                } else {
                    UrlDecision.Allow
                }
            }

            SocialPlatform.X -> {
                if (rule.blockExploreOrSearch && (url.contains("/explore") || url.contains("/i/trends"))) {
                    UrlDecision.BlockAndGoHome(
                        homeUrl = "https://x.com/home",
                        toastMessage = "Explore blocked by ZappFeed",
                        blockType = "shortform"
                    )
                } else if (rule.blockSecondary && url.contains("/i/immersive_timeline")) {
                    UrlDecision.BlockAndGoHome(
                        homeUrl = "https://x.com/home",
                        toastMessage = "Video swipe blocked by ZappFeed",
                        blockType = "shortform"
                    )
                } else {
                    UrlDecision.Allow
                }
            }
        }
    }

    fun buildInjectionScript(platform: SocialPlatform, rule: PlatformRuleEntity): String {
        if (platform == SocialPlatform.INSTAGRAM) {
            return InstagramScriptBuilder.buildBootstrapScript(rule)
        }
        val css = buildCss(platform, rule)
            .replace("\\", "\\\\")
            .replace("`", "\\`")
            .replace("$", "\\$")

        val configJson = """
            {
              "platform": "${platform.id}",
              "blockShortForm": ${rule.blockShortForm},
              "blockExplore": ${rule.blockExploreOrSearch},
              "blockAds": ${rule.blockAds},
              "blockSuggested": ${rule.blockSuggested},
              "blockSecondary": ${rule.blockSecondary},
              "extra": ${rule.extraSettingEnabled}
            }
        """.trimIndent()

        return """
            (function() {
              try {
                window.__flCfg = $configJson;

                var styleId = 'zappfeed-dynamic-style';
                var styleEl = document.getElementById(styleId);
                if (!styleEl) {
                  styleEl = document.createElement('style');
                  styleEl.id = styleId;
                  (document.head || document.documentElement).appendChild(styleEl);
                }
                if (styleEl.textContent !== `$css`) {
                  styleEl.textContent = `$css`;
                }

                var statsQueue = { ad: 0, suggested: 0, shortform: 0 };
                var statsTimer = null;
                function report(type) {
                  if (!statsQueue.hasOwnProperty(type)) return;
                  statsQueue[type]++;
                  if (!statsTimer) {
                    statsTimer = setTimeout(function() {
                      statsTimer = null;
                      try {
                        if (window.ZappFeedBridge && typeof window.ZappFeedBridge.onBlocked === 'function') {
                          if (statsQueue.ad > 0) window.ZappFeedBridge.onBlocked('ad');
                          if (statsQueue.suggested > 0) window.ZappFeedBridge.onBlocked('suggested');
                          if (statsQueue.shortform > 0) window.ZappFeedBridge.onBlocked('shortform');
                        }
                      } catch (e) {}
                      statsQueue.ad = 0;
                      statsQueue.suggested = 0;
                      statsQueue.shortform = 0;
                    }, 900);
                  }
                }

                function notifyRouteBlock(msg) {
                  try {
                    if (window.ZappFeedBridge && typeof window.ZappFeedBridge.onRouteBlocked === 'function') {
                      window.ZappFeedBridge.onRouteBlocked(msg);
                    }
                  } catch (e) {}
                }

                function hideNode(el, type) {
                  if (!el || el.nodeType !== 1 || el.getAttribute('data-fl-hidden') === type) return;
                  el.setAttribute('data-fl-hidden', type);
                  el.style.setProperty('display', 'none', 'important');
                  report(type);
                }

                function restoreHidden(type) {
                  document.querySelectorAll('[data-fl-hidden="' + type + '"]').forEach(function(el) {
                    el.removeAttribute('data-fl-hidden');
                    el.style.removeProperty('display');
                  });
                }

                function checkSpaRoute() {
                  var cfg = window.__flCfg;
                  if (!cfg) return;
                  var path = (window.location.pathname || '').toLowerCase();
                  if (cfg.platform === 'youtube') {
                    if (cfg.blockShortForm && path.indexOf('/shorts') === 0) {
                      var m = window.location.pathname.match(/\/shorts\/([A-Za-z0-9_-]+)/);
                      if (cfg.extra && m && m[1]) {
                        notifyRouteBlock('Opened Short as normal video');
                        window.location.replace('/watch?v=' + m[1]);
                      } else {
                        notifyRouteBlock('Shorts blocked by ZappFeed');
                        window.location.replace('/');
                      }
                    }
                  } else if (cfg.platform === 'snapchat') {
                    if (cfg.blockShortForm && path.indexOf('/spotlight') !== -1) {
                      notifyRouteBlock('Spotlight blocked by ZappFeed');
                      window.location.replace('/');
                    } else if (cfg.blockExplore && path.indexOf('/discover') !== -1) {
                      notifyRouteBlock('Discover blocked by ZappFeed');
                      window.location.replace('/');
                    }
                  } else if (cfg.platform === 'x') {
                    if (cfg.blockExplore && (path.indexOf('/explore') === 0 || path.indexOf('/i/trends') === 0)) {
                      notifyRouteBlock('Explore blocked by ZappFeed');
                      window.location.replace('/home');
                    } else if (cfg.blockSecondary && path.indexOf('/i/immersive_timeline') === 0) {
                      notifyRouteBlock('Video swipe blocked by ZappFeed');
                      window.location.replace('/home');
                    }
                  }
                }

                function scanRoot(root) {
                  var cfg = window.__flCfg;
                  if (!cfg || !root || !root.querySelectorAll) return;

                  if (cfg.platform === 'youtube') {
                    if (cfg.blockShortForm) {
                      root.querySelectorAll('ytm-pivot-bar-item-renderer').forEach(function(tab) {
                        var label = (tab.innerText || '').trim().toLowerCase();
                        if (label === 'shorts' || tab.querySelector('.pivot-shorts')) {
                          hideNode(tab, 'shortform');
                        }
                      });
                      root.querySelectorAll('ytm-reel-shelf-renderer, ytm-shorts-lockup-view-model, grid-shelf-view-model').forEach(function(shelf) {
                        var t = (shelf.innerText || '').toLowerCase();
                        var tag = shelf.tagName.toLowerCase();
                        if (tag.indexOf('reel') !== -1 || tag.indexOf('shorts') !== -1 || t.indexOf('shorts') !== -1) {
                          hideNode(shelf, 'shortform');
                        }
                      });
                      root.querySelectorAll('a[href*="/shorts/"]').forEach(function(a) {
                        var card = a.closest('ytm-rich-item-renderer, ytm-video-with-context-renderer, ytm-compact-video-renderer');
                        if (card) hideNode(card, 'shortform');
                      });
                    }
                    if (cfg.blockAds) {
                      root.querySelectorAll('ytm-promoted-sparkles-web-renderer, ytm-ad-slot-renderer, ytm-promoted-video-renderer, ytm-companion-ad-renderer').forEach(function(ad) {
                        hideNode(ad, 'ad');
                      });
                    }
                    var homeBannerId = 'zappfeed-yt-home-banner';
                    var existingBanner = document.getElementById(homeBannerId);
                    var onYtHome = (window.location.pathname === '/' || window.location.pathname === '');
                    if (cfg.blockExplore && onYtHome) {
                      document.querySelectorAll('ytm-rich-grid-renderer').forEach(function(g) {
                        g.style.setProperty('display', 'none', 'important');
                      });
                      if (!existingBanner && document.body) {
                        var b = document.createElement('div');
                        b.id = homeBannerId;
                        b.style.cssText = 'margin:48px 20px;padding:28px 20px;border-radius:20px;background:#0E0E14;color:#FFFFFF;border:2px solid #D2FF3A;text-align:center;font-family:sans-serif;';
                        b.innerHTML = '<div style="font-weight:800;font-size:16px;margin-bottom:6px;">Home Feed Hidden</div><div style="font-size:13px;color:rgba(255,255,255,0.75);">Use Search or Subscriptions to watch intentionally.</div>';
                        document.body.appendChild(b);
                      }
                    } else if (existingBanner) {
                      existingBanner.remove();
                      document.querySelectorAll('ytm-rich-grid-renderer').forEach(function(g) {
                        g.style.removeProperty('display');
                      });
                    }
                  } else if (cfg.platform === 'snapchat') {
                    if (cfg.blockShortForm) {
                      root.querySelectorAll('a[href*="spotlight"], button, [role="tab"]').forEach(function(el) {
                        var txt = (el.innerText || el.getAttribute('aria-label') || '').trim().toLowerCase();
                        if (txt === 'spotlight') hideNode(el, 'shortform');
                      });
                    }
                    if (cfg.blockExplore) {
                      root.querySelectorAll('a[href*="discover"], button, [role="tab"]').forEach(function(el) {
                        var txt = (el.innerText || el.getAttribute('aria-label') || '').trim().toLowerCase();
                        if (txt === 'discover') hideNode(el, 'shortform');
                      });
                    }
                  } else if (cfg.platform === 'x') {
                    if (cfg.blockShortForm) {
                      var tabs = Array.from(document.querySelectorAll('[role="tablist"] [role="tab"]'));
                      var forYouTab = tabs.find(function(t) { return /for you/i.test(t.innerText || ''); });
                      var followingTab = tabs.find(function(t) { return /following/i.test(t.innerText || ''); });
                      if (forYouTab) {
                        if (cfg.extra && followingTab && forYouTab.getAttribute('aria-selected') === 'true') {
                          followingTab.click();
                        }
                        hideNode(forYouTab.parentElement || forYouTab, 'shortform');
                      }
                    }
                    if (cfg.blockAds) {
                      root.querySelectorAll('article[data-testid="tweet"]').forEach(function(tw) {
                        if (tw.getAttribute('data-fl-hidden')) return;
                        var spans = tw.querySelectorAll('span');
                        for (var i = 0; i < spans.length; i++) {
                          var s = (spans[i].textContent || '').trim();
                          if (s === 'Ad' || s === 'Promoted') {
                            hideNode(tw.closest('[data-testid="cellInnerDiv"]') || tw, 'ad');
                            break;
                          }
                        }
                      });
                    }
                    if (cfg.blockSuggested) {
                      root.querySelectorAll('[data-testid="cellInnerDiv"]').forEach(function(cell) {
                        if (cell.getAttribute('data-fl-hidden')) return;
                        var t = (cell.innerText || '').slice(0, 200).trim();
                        if (/^Who to follow/i.test(t) || /Suggested for you/i.test(t)) {
                          hideNode(cell, 'suggested');
                        }
                      });
                    }
                  }
                }

                function refreshAll() {
                  var cfg = window.__flCfg;
                  if (!cfg) return;
                  if (!cfg.blockAds) restoreHidden('ad');
                  if (!cfg.blockSuggested) restoreHidden('suggested');
                  if (!cfg.blockShortForm) restoreHidden('shortform');
                  checkSpaRoute();
                  scanRoot(document);
                }

                // Event-driven SPA route hooks & rAF-batched MutationObserver (zero 350ms polling!)
                if (!window.__flHistoryHooked) {
                  window.__flHistoryHooked = true;
                  var origPush = history.pushState;
                  var origReplace = history.replaceState;
                  history.pushState = function() {
                    var res = origPush.apply(this, arguments);
                    setTimeout(refreshAll, 60);
                    return res;
                  };
                  history.replaceState = function() {
                    var res = origReplace.apply(this, arguments);
                    setTimeout(refreshAll, 60);
                    return res;
                  };
                  window.addEventListener('popstate', function() {
                    setTimeout(refreshAll, 60);
                  });
                }

                if (!window.__flObserver) {
                  var pendingNodes = new Set();
                  var rafScheduled = false;
                  function flushPending() {
                    rafScheduled = false;
                    var batch = Array.from(pendingNodes);
                    pendingNodes.clear();
                    for (var i = 0; i < batch.length; i++) {
                      if (batch[i] && batch[i].isConnected) {
                        scanRoot(batch[i]);
                      }
                    }
                  }
                  window.__flObserver = new MutationObserver(function(mutations) {
                    for (var i = 0; i < mutations.length; i++) {
                      var added = mutations[i].addedNodes;
                      if (!added) continue;
                      for (var j = 0; j < added.length; j++) {
                        if (added[j].nodeType === 1) pendingNodes.add(added[j]);
                      }
                    }
                    if (!rafScheduled && pendingNodes.size > 0) {
                      rafScheduled = true;
                      (window.requestAnimationFrame || setTimeout)(flushPending, 16);
                    }
                  });
                  if (document.documentElement) {
                    window.__flObserver.observe(document.documentElement, { childList: true, subtree: true });
                  }
                }

                refreshAll();
              } catch (err) {}
            })();
        """.trimIndent()
    }

    private fun buildCss(platform: SocialPlatform, rule: PlatformRuleEntity): String {
        val rules = mutableListOf<String>()
        when (platform) {
            SocialPlatform.INSTAGRAM -> {
                // Handled exclusively by InstagramScriptBuilder
            }

            SocialPlatform.YOUTUBE -> {
                if (rule.blockShortForm) {
                    rules += """
                        ytm-reel-shelf-renderer,
                        ytm-shorts-lockup-view-model,
                        ytm-pivot-bar-item-renderer:has(.pivot-shorts),
                        ytm-rich-section-renderer:has(ytm-reel-shelf-renderer),
                        a[href^="/shorts/"] {
                            display: none !important;
                        }
                    """.trimIndent()
                }
                if (rule.blockAds) {
                    rules += """
                        ytm-promoted-sparkles-web-renderer,
                        ytm-ad-slot-renderer,
                        ytm-promoted-video-renderer,
                        ytm-companion-ad-renderer,
                        .ytp-ad-overlay-container {
                            display: none !important;
                        }
                    """.trimIndent()
                }
                if (rule.blockSecondary) {
                    rules += """
                        ytm-comments-entry-point-header-renderer,
                        ytm-item-section-renderer[section-identifier="comment-item-section"] {
                            display: none !important;
                        }
                    """.trimIndent()
                }
            }

            SocialPlatform.SNAPCHAT -> {
                if (rule.blockShortForm) {
                    rules += """
                        a[href*="spotlight"],
                        [aria-label*="Spotlight" i] {
                            display: none !important;
                        }
                    """.trimIndent()
                }
                if (rule.blockExploreOrSearch) {
                    rules += """
                        a[href*="discover"],
                        [aria-label*="Discover" i] {
                            display: none !important;
                        }
                    """.trimIndent()
                }
                if (rule.extraSettingEnabled) {
                    rules += """
                        body {
                            overflow-x: hidden !important;
                        }
                    """.trimIndent()
                }
            }

            SocialPlatform.X -> {
                if (rule.blockExploreOrSearch) {
                    rules += """
                        a[href="/explore"],
                        [data-testid="AppTabBar_Explore_Link"],
                        [aria-label="Timeline: Explore"] {
                            display: none !important;
                        }
                    """.trimIndent()
                }
                if (rule.blockAds) {
                    rules += """
                        [data-testid="placementTracking"] {
                            display: none !important;
                        }
                    """.trimIndent()
                }
            }
        }
        return rules.joinToString("\n")
    }
}
