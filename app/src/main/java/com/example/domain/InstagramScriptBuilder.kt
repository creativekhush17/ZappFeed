package com.example.domain

import com.example.data.local.PlatformRuleEntity

/**
 * Generates ZappFeed's isolated, high-performance Instagram page engine:
 *  - One-time idempotent bootstrap (config-only updates on rule toggles; no full re-parsing).
 *  - Zero 350ms full-DOM polling (incremental MutationObserver + rAF batching).
 *  - Pre-render fetch + XMLHttpRequest JSON stripping for Ads, Reels, Suggested posts, and
 *    Follow suggestions while strictly preserving Stories tray & pagination cursors.
 *  - Smart "You're all caught up" banner & scroll-sentinel nudge so Home feed never blanks.
 *  - Context-tagged CSS rules preventing visual flashes and sticky scroll locks on Home.
 *  - Scoped single-item DM & Story Reel guard with vertical swipe/scroll/auto-advance lock
 *    that shows ZappFeed's black block screen and returns straight to chat.
 */
object InstagramScriptBuilder {

    fun buildConfigUpdateScript(rule: PlatformRuleEntity): String {
        val cfg = configJson(rule)
        val css = escapeTemplateLiteral(buildCss(rule))
        return """
            (function() {
              try {
                if (typeof window.__flIgUpdateConfig === 'function') {
                  window.__flIgUpdateConfig($cfg, `$css`);
                }
              } catch (e) {}
            })();
        """.trimIndent()
    }

    fun buildSyncPermitScript(permit: InstagramReelPermit?): String {
        if (permit == null) {
            return """
                (function() {
                  try {
                    window.__flIgScope = { origin: 'none', shortcode: null, returnUrl: null };
                    window.__flIgOverlayShown = false;
                    window.__flIgFirstVideoKey = null;
                    if (document.documentElement) {
                      document.documentElement.classList.remove('fl-ctx-single-reel');
                    }
                    if (typeof window.__flIgUnlockScrollContainers === 'function') {
                      window.__flIgUnlockScrollContainers();
                    }
                    if (window.ZappFeedBridge && typeof window.ZappFeedBridge.setSingleReelActive === 'function') {
                      window.ZappFeedBridge.setSingleReelActive(false, '');
                    }
                  } catch (e) {}
                })();
            """.trimIndent()
        }
        val originStr = when (permit.origin) {
            InstagramReelOrigin.DIRECT_MESSAGE -> "direct"
            InstagramReelOrigin.STORY -> "story"
            InstagramReelOrigin.NONE -> "none"
        }
        val quotedCode = jsQuote(permit.shortcode)
        val quotedReturn = jsQuote(permit.returnUrl)
        return """
            (function() {
              try {
                window.__flIgScope = {
                  origin: '$originStr',
                  shortcode: $quotedCode,
                  returnUrl: $quotedReturn
                };
                window.__flIgBlockedReturnUrl = $quotedReturn;
                window.__flIgOverlayShown = false;
                window.__flIgFirstVideoKey = null;
                if (document.documentElement) {
                  document.documentElement.classList.add('fl-ctx-single-reel');
                }
                if (typeof window.__flIgSyncReelLock === 'function') {
                  window.__flIgSyncReelLock();
                } else if (window.ZappFeedBridge && typeof window.ZappFeedBridge.setSingleReelActive === 'function') {
                  window.ZappFeedBridge.setSingleReelActive(true, $quotedReturn);
                }
              } catch (e) {}
            })();
        """.trimIndent()
    }

    fun buildBootstrapScript(rule: PlatformRuleEntity): String {
        val cfg = configJson(rule)
        val css = escapeTemplateLiteral(buildCss(rule))

        return """
            (function() {
              try {
                var initialCfg = $cfg;
                var initialCss = `$css`;

                if (window.__flIgEngineInstalled) {
                  if (typeof window.__flIgUpdateConfig === 'function') {
                    window.__flIgUpdateConfig(initialCfg, initialCss);
                  }
                  return;
                }
                window.__flIgEngineInstalled = true;
                window.__flIgCfg = initialCfg;
                window.__flIgScope = window.__flIgScope || {
                  origin: 'none',
                  shortcode: null,
                  returnUrl: null
                };

                function applyStyle(cssText) {
                  var styleId = 'focuslite-ig-style';
                  var el = document.getElementById(styleId);
                  if (!el) {
                    el = document.createElement('style');
                    el.id = styleId;
                    (document.head || document.documentElement).appendChild(el);
                  }
                  if (el.textContent !== cssText) {
                    el.textContent = cssText;
                  }
                }
                applyStyle(initialCss);

                // Throttled stats reporting (avoids spamming Kotlin bridge during fast scrolling)
                var statsQueue = { ad: 0, suggested: 0, shortform: 0 };
                var statsTimer = null;
                function reportBlocked(type) {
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

                function requestPermit(origin, shortcode, returnUrl) {
                  window.__flIgScope = {
                    origin: origin,
                    shortcode: shortcode,
                    returnUrl: returnUrl
                  };
                  try {
                    if (window.ZappFeedBridge && typeof window.ZappFeedBridge.requestScopedReelPermit === 'function') {
                      window.ZappFeedBridge.requestScopedReelPermit(origin, shortcode, returnUrl);
                    }
                  } catch (e) {}
                }

                function pauseAllVideos() {
                  try {
                    var vids = document.querySelectorAll('video');
                    for (var i = 0; i < vids.length; i++) {
                      try {
                        vids[i].pause();
                        vids[i].muted = true;
                      } catch (e) {}
                    }
                  } catch (e) {}
                }

                function triggerReelsBlockedOverlay(reason) {
                  var ret = (window.__flIgScope && window.__flIgScope.returnUrl) || window.__flIgBlockedReturnUrl || '';
                  if (!ret) {
                    var p = (window.location.pathname || '').toLowerCase();
                    if (p === '/direct' || p.indexOf('/direct/') === 0) {
                      ret = window.location.href;
                    }
                  }
                  pauseAllVideos();
                  if (window.__flIgOverlayShown) return;
                  window.__flIgOverlayShown = true;
                  window.__flIgScope = { origin: 'none', shortcode: null, returnUrl: null };
                  window.__flIgFirstVideoKey = null;
                  if (typeof window.__flIgUnlockScrollContainers === 'function') {
                    window.__flIgUnlockScrollContainers();
                  }
                  try {
                    if (window.ZappFeedBridge && typeof window.ZappFeedBridge.setSingleReelActive === 'function') {
                      window.ZappFeedBridge.setSingleReelActive(false, ret);
                    }
                  } catch (e) {}
                  try {
                    if (window.ZappFeedBridge && typeof window.ZappFeedBridge.onReelsBlockedOverlay === 'function') {
                      window.ZappFeedBridge.onReelsBlockedOverlay(reason || 'scroll', ret);
                      return;
                    }
                  } catch (e) {}
                  revokePermitAndReturn('Reels blocked by ZappFeed');
                }

                // Close an in-page Instagram video modal dialog cleanly when returning from overlay
                window.__flIgDismissOverlayDialog = function() {
                  try {
                    window.__flIgOverlayShown = false;
                    window.__flIgFirstVideoKey = null;
                    lastReportedReelActive = false;
                    lastScrollAnchorTop = -1;
                    unlockScrollContainers();
                    if (document.documentElement) {
                      document.documentElement.classList.remove('fl-ctx-single-reel');
                    }
                    var dlgs = document.querySelectorAll('div[role="dialog"], div[role="presentation"]');
                    for (var i = 0; i < dlgs.length; i++) {
                      if (dlgs[i].querySelector('video')) {
                        var closeBtn = dlgs[i].querySelector(
                          'button[aria-label="Close"], svg[aria-label="Close"], [role="button"][aria-label="Close"], ' +
                          'button[aria-label="Back"], svg[aria-label="Back"], [role="button"][aria-label="Back"], ' +
                          'button[aria-label="Dismiss"], [role="button"][aria-label="Dismiss"]'
                        );
                        if (closeBtn) {
                          (closeBtn.closest('button, [role="button"]') || closeBtn).click();
                          return true;
                        }
                      }
                    }
                  } catch (e) {}
                  return false;
                };

                function revokePermitAndReturn(toastMsg) {
                  var ret = (window.__flIgScope && window.__flIgScope.returnUrl) || window.__flIgBlockedReturnUrl;
                  pauseAllVideos();
                  window.__flIgScope = { origin: 'none', shortcode: null, returnUrl: null };
                  if (toastMsg) notifyRouteBlock(toastMsg);
                  try {
                    if (window.ZappFeedBridge && typeof window.ZappFeedBridge.exitScopedReel === 'function') {
                      window.ZappFeedBridge.exitScopedReel();
                      return;
                    }
                  } catch (e) {}
                  if (ret) {
                    window.location.replace(ret);
                  } else {
                    window.location.replace('/');
                  }
                }

                function extractShortcode(urlOrPath) {
                  if (!urlOrPath) return null;
                  var m = String(urlOrPath).match(/\/(?:reel|reels)\/([A-Za-z0-9_-]{5,})(?:\/|\?|#|$)/i);
                  if (!m || !m[1]) return null;
                  var low = m[1].toLowerCase();
                  if (low === 'videos' || low === 'audio' || low === 'recent' || low === 'trending' || low === 'discover' || low === 'create') {
                    return null;
                  }
                  return m[1];
                }

                function isGeneralReelsPath(path) {
                  var p = (path || '').toLowerCase();
                  if (p === '/reels' || p === '/reels/' ||
                      p.indexOf('/reels/videos') === 0 ||
                      p.indexOf('/reels/audio') === 0 ||
                      p.indexOf('/clips/') === 0 ||
                      p === '/clips' ||
                      p.indexOf('/tv/') === 0) {
                    return true;
                  }
                  return /^\/[a-z0-9._]+\/reels(?:\/|$)/i.test(p);
                }

                function hasVisibleDialogReel() {
                  var path = (window.location.pathname || '/').toLowerCase();
                  var isDm = path === '/direct' || path.indexOf('/direct/') === 0;
                  var isPost = path.indexOf('/p/') === 0;
                  if (!isDm && !isPost && path.indexOf('/stories/') !== 0) {
                    return false;
                  }
                  var dlgs = document.querySelectorAll('div[role="dialog"], div[role="presentation"]');
                  for (var i = 0; i < dlgs.length; i++) {
                    var dlg = dlgs[i];
                    if (dlg.querySelector('video')) {
                      var rect = dlg.getBoundingClientRect ? dlg.getBoundingClientRect() : null;
                      if (!rect || (rect.height > 200 && rect.width > 160)) {
                        return true;
                      }
                    }
                  }
                  // Fallback: on DM threads, detect fullscreen fixed-overlay or tall playing video players
                  // even when Instagram omits role="dialog" or letterboxes a landscape Reel.
                  if (isDm) {
                    var vids = document.querySelectorAll('video');
                    var vh = window.innerHeight || 700;
                    var vw = window.innerWidth || 360;
                    for (var v = 0; v < vids.length; v++) {
                      var vid = vids[v];
                      var vr = vid.getBoundingClientRect ? vid.getBoundingClientRect() : null;
                      if (vr && vr.height >= vh * 0.45 && vr.width >= vw * 0.55) {
                        return true;
                      }
                      var cur = vid.parentElement;
                      var depth = 0;
                      while (cur && cur !== document.body && cur !== document.documentElement && depth < 10) {
                        depth++;
                        if (cur.tagName === 'MAIN' || (cur.getAttribute && cur.getAttribute('role') === 'main')) break;
                        try {
                          var cs = window.getComputedStyle ? window.getComputedStyle(cur) : null;
                          if (cs && cs.position === 'fixed') {
                            var zi = parseInt(cs.zIndex, 10);
                            var cr = cur.getBoundingClientRect ? cur.getBoundingClientRect() : null;
                            var hasComposer = !!(cur.querySelector && cur.querySelector('textarea, [contenteditable="true"], input[placeholder*="Message" i]'));
                            if (!hasComposer && zi >= 10 && cr && cr.height >= vh * 0.75 && cr.width >= vw * 0.75) {
                              return true;
                            }
                          }
                        } catch (e) {}
                        cur = cur.parentElement;
                      }
                    }
                  }
                  return false;
                }

                function unlockScrollContainers() {
                  document.querySelectorAll('.fl-reel-scroll-locked').forEach(function(el) {
                    el.classList.remove('fl-reel-scroll-locked');
                  });
                }
                window.__flIgUnlockScrollContainers = unlockScrollContainers;

                function lockAncestorsOfVideo(videoEl) {
                  if (!videoEl || !videoEl.parentElement) return;
                  var cur = videoEl.parentElement;
                  var depth = 0;
                  while (cur && cur !== document.documentElement && depth < 14) {
                    depth++;
                    try {
                      var cs = window.getComputedStyle ? window.getComputedStyle(cur) : null;
                      if (cs && (
                        cs.overflowY === 'auto' ||
                        cs.overflowY === 'scroll' ||
                        (cs.scrollSnapType && cs.scrollSnapType !== 'none')
                      )) {
                        cur.classList.add('fl-reel-scroll-locked');
                      }
                    } catch (e) {}
                    if (cur.getAttribute && cur.getAttribute('role') === 'dialog') break;
                    cur = cur.parentElement;
                  }
                }

                var lastReportedReelActive = false;
                function syncReelLockState() {
                  var cfg = window.__flIgCfg;
                  var path = (window.location.pathname || '/').toLowerCase();
                  var sc = extractShortcode(path);
                  var dialogReel = hasVisibleDialogReel();
                  var active = !!(cfg && cfg.blockShortForm && (sc || dialogReel || document.documentElement.classList.contains('fl-ctx-single-reel')));

                  if (active) {
                    var ret = (window.__flIgScope && window.__flIgScope.returnUrl) || window.__flIgBlockedReturnUrl || '';
                    if (dialogReel && !ret) {
                      ret = window.location.href;
                      window.__flIgBlockedReturnUrl = ret;
                    }
                    document.querySelectorAll('div[role="dialog"] video, div[role="presentation"] video, main video, video').forEach(function(v) {
                      var vr = v.getBoundingClientRect ? v.getBoundingClientRect() : null;
                      var inDialog = !!(v.closest && v.closest('div[role="dialog"], div[role="presentation"]'));
                      var isLarge = !!(vr && vr.height >= (window.innerHeight || 700) * 0.35 && vr.width >= (window.innerWidth || 360) * 0.45);
                      if (sc || inDialog || (dialogReel && isLarge)) {
                        lockAncestorsOfVideo(v);
                        lockSingleReelVideo(v);
                      }
                    });
                    if (!lastReportedReelActive) {
                      lastReportedReelActive = true;
                      try {
                        if (window.ZappFeedBridge && typeof window.ZappFeedBridge.setSingleReelActive === 'function') {
                          window.ZappFeedBridge.setSingleReelActive(true, ret);
                        }
                      } catch (e) {}
                    }
                  } else {
                    unlockScrollContainers();
                    if (lastReportedReelActive) {
                      lastReportedReelActive = false;
                      window.__flIgFirstVideoKey = null;
                      try {
                        if (window.ZappFeedBridge && typeof window.ZappFeedBridge.setSingleReelActive === 'function') {
                          window.ZappFeedBridge.setSingleReelActive(false, '');
                        }
                      } catch (e) {}
                    }
                  }
                  return active;
                }
                window.__flIgSyncReelLock = syncReelLockState;

                function syncContextClasses() {
                  var root = document.documentElement;
                  if (!root) return;
                  var path = (window.location.pathname || '/').toLowerCase();
                  var sc = extractShortcode(path);
                  var isDirect = path === '/direct' || path.indexOf('/direct/') === 0;
                  var isStories = path.indexOf('/stories/') === 0;
                  var isExplore = path === '/explore' || path.indexOf('/explore/') === 0;
                  var isHome = path === '/' || path === '';
                  var dialogReel = hasVisibleDialogReel();
                  var isSingleReel = !!(dialogReel || (sc && window.__flIgScope && window.__flIgScope.shortcode &&
                    window.__flIgScope.shortcode.toLowerCase() === sc.toLowerCase()));

                  var classes = ['fl-ctx-home', 'fl-ctx-explore', 'fl-ctx-direct', 'fl-ctx-stories', 'fl-ctx-single-reel', 'fl-strict-dm'];
                  for (var i = 0; i < classes.length; i++) root.classList.remove(classes[i]);

                  if (isHome) {
                    root.classList.add('fl-ctx-home');
                    // Home feed must NEVER remain scroll-locked by a stale single-Reel class
                    root.classList.remove('fl-ctx-single-reel');
                    unlockScrollContainers();
                  }
                  if (isExplore) root.classList.add('fl-ctx-explore');
                  if (isDirect) root.classList.add('fl-ctx-direct');
                  if (isStories) root.classList.add('fl-ctx-stories');
                  if (!isHome && isSingleReel) root.classList.add('fl-ctx-single-reel');
                  if (window.__flIgCfg && window.__flIgCfg.blockSecondary) root.classList.add('fl-strict-dm');

                  // Once back on a non-Reel context (with no dialog Reel open), clear JS scope state and reset overlay latch
                  if (!sc && !dialogReel && !isGeneralReelsPath(path) && (isDirect || isStories || isHome || isExplore)) {
                    window.__flIgScope = { origin: 'none', shortcode: null, returnUrl: null };
                    window.__flIgOverlayShown = false;
                  }
                  syncReelLockState();
                }

                function isInStoriesTray(el) {
                  if (!el || !el.closest) return false;
                  if (el.closest('[data-fl-stories-bar="1"]')) return true;
                  var ul = el.closest('ul');
                  if (ul && ul.querySelector('a[href*="/stories/"], button[aria-label*="Story" i]')) {
                    return true;
                  }
                  return false;
                }

                function hideNode(el, type) {
                  if (!el || el.nodeType !== 1) return;
                  var tag = (el.tagName || '').toUpperCase();
                  if (tag === 'HTML' || tag === 'BODY' || tag === 'MAIN') return;
                  if (el.getAttribute && el.getAttribute('role') === 'main') return;
                  if (el.id === 'zappfeed-caught-up-banner') return;
                  if (isInStoriesTray(el)) return;
                  if (tag !== 'ARTICLE' && el.querySelectorAll) {
                    if (el.querySelectorAll('article').length > 1) return;
                    if (el.querySelectorAll('a[href*="/stories/"]').length > 2) return;
                  }
                  if (el.getAttribute('data-fl-hidden') === type) return;
                  el.setAttribute('data-fl-hidden', type);
                  el.style.setProperty('display', 'none', 'important');
                  reportBlocked(type);
                }

                function restoreHidden(type) {
                  document.querySelectorAll('[data-fl-hidden="' + type + '"]').forEach(function(el) {
                    el.removeAttribute('data-fl-hidden');
                    el.style.removeProperty('display');
                    el.removeAttribute('data-fl-checked');
                  });
                }

                // ==============================================================
                // LAYER 1: PRE-RENDER FETCH & XHR JSON FILTER (ADS + REELS)
                // Strips ads and Reels items from API JSON before React paints!
                // ==============================================================
                function isAdObject(obj) {
                  if (!obj || typeof obj !== 'object') return false;
                  if (obj.ad || obj.ad_id || obj.ad_action || obj.is_ad === true ||
                      obj.is_sponsored === true || obj.sponsored_data || obj.dr_ad_type ||
                      obj.injected || obj.product_type === 'ad') {
                    return true;
                  }
                  if (typeof obj.label === 'string' && obj.label.trim().toLowerCase() === 'sponsored') {
                    return true;
                  }
                  var m = obj.media || obj.media_or_ad;
                  if (m && (m.ad_id || m.ad_action || m.is_ad === true || m.injected || m.is_paid_partnership === true || m.sponsored_data)) {
                    return true;
                  }
                  return false;
                }

                function isClipsReelObject(obj) {
                  if (!obj || typeof obj !== 'object') return false;
                  if (obj.clips_netego || obj.reels_chaining || obj.clips_metadata) return true;
                  var m = obj.media || obj.media_or_ad || obj;
                  if (m && (m.product_type === 'clips' || m.clips_metadata)) {
                    return true;
                  }
                  return false;
                }

                function isFollowingUser(media) {
                  if (!media || typeof media !== 'object') return null;
                  var fs = media.user && media.user.friendship_status;
                  if (fs && typeof fs.following === 'boolean') {
                    if (fs.following === true) return true;
                    // Allow collab posts when at least one coauthor is followed
                    if (Array.isArray(media.coauthor_producers)) {
                      for (var c = 0; c < media.coauthor_producers.length; c++) {
                        var cfs = media.coauthor_producers[c] && media.coauthor_producers[c].friendship_status;
                        if (cfs && cfs.following === true) return true;
                      }
                    }
                    return false;
                  }
                  return null;
                }

                function isSuggestedObject(obj) {
                  if (!obj || typeof obj !== 'object') return false;
                  // NEVER drop end_of_feed_demarcator so Instagram cleanly marks end of followed posts!
                  if (obj.end_of_feed_demarcator) return false;
                  if (obj.explore_story || obj.suggested_users || obj.bloks_netego ||
                      obj.follow_chaining || obj.suggested_businesses ||
                      obj.threads_in_feed_unit || obj.in_feed_catalog_invitations) {
                    return true;
                  }
                  var m = obj.media || obj.media_or_ad;
                  if (m) {
                    var inv = String(m.inventory_source || '').toLowerCase();
                    if (inv.indexOf('recommended') !== -1 || inv.indexOf('suggested') !== -1 ||
                        inv.indexOf('explore') !== -1 || inv.indexOf('discover') !== -1 ||
                        inv.indexOf('clips') !== -1 || inv.indexOf('top_accounts') !== -1 ||
                        inv.indexOf('similar_user') !== -1) {
                      return true;
                    }
                    if (m.explore_story || m.follow_hashtag_info) return true;
                    var follows = isFollowingUser(m);
                    if (follows === false) return true;
                  }
                  return false;
                }

                var homeHiddenInRow = 0;
                var homeVisibleKept = 0;
                var caughtUpDetected = false;
                var scrollNudgeTimer = null;

                function scheduleScrollNudge() {
                  if (scrollNudgeTimer) return;
                  scrollNudgeTimer = setTimeout(function() {
                    scrollNudgeTimer = null;
                    try {
                      window.dispatchEvent(new Event('scroll'));
                    } catch (e) {}
                  }, 700);
                }

                function upsertCaughtUpBanner(show) {
                  var id = 'zappfeed-caught-up-banner';
                  var existing = document.getElementById(id);
                  if (!show) {
                    if (existing) existing.remove();
                    return;
                  }
                  var path = (window.location.pathname || '/').toLowerCase();
                  if (path !== '/' && path !== '') return;
                  var mainEl = document.querySelector('main') || document.querySelector('[role="main"]');
                  if (!mainEl) return;
                  if (existing) {
                    // Keep banner positioned at the very bottom of main
                    if (mainEl.lastElementChild !== existing) {
                      mainEl.appendChild(existing);
                    }
                    return;
                  }
                  var card = document.createElement('div');
                  card.id = id;
                  card.style.cssText = 'margin:24px 16px 96px;padding:24px 20px;border-radius:22px;background:#0E0E14;color:#FFFFFF;border:2px solid #D2FF3A;box-shadow:4px 4px 0 #D2FF3A;text-align:center;font-family:-apple-system,BlinkMacSystemFont,sans-serif;';
                  card.innerHTML =
                    '<div style="display:inline-block;padding:4px 10px;border-radius:999px;background:#D2FF3A;color:#0E0E14;font-size:10px;font-weight:800;letter-spacing:0.6px;margin-bottom:10px;">FOLLOWING ONLY</div>' +
                    '<div style="font-size:18px;font-weight:800;margin-bottom:6px;">You\'re all caught up</div>' +
                    '<div style="font-size:13px;line-height:1.45;color:rgba(255,255,255,0.78);margin-bottom:16px;">Suggested posts, Reels, and follow suggestions are hidden so you only see people you follow.</div>' +
                    '<div style="display:flex;gap:10px;justify-content:center;flex-wrap:wrap;">' +
                      '<button type="button" id="zf-btn-following" style="padding:10px 16px;border-radius:999px;border:1.5px solid #0E0E14;background:#D2FF3A;color:#0E0E14;font-size:13px;font-weight:700;cursor:pointer;">Following Feed</button>' +
                      '<button type="button" id="zf-btn-refresh" style="padding:10px 16px;border-radius:999px;border:1.5px solid rgba(255,255,255,0.35);background:transparent;color:#FFFFFF;font-size:13px;font-weight:600;cursor:pointer;">Refresh</button>' +
                    '</div>';
                  mainEl.appendChild(card);
                  var btnF = document.getElementById('zf-btn-following');
                  if (btnF) {
                    btnF.addEventListener('click', function() {
                      window.location.href = 'https://www.instagram.com/?variant=following';
                    });
                  }
                  var btnR = document.getElementById('zf-btn-refresh');
                  if (btnR) {
                    btnR.addEventListener('click', function() {
                      window.location.reload();
                    });
                  }
                }

                function filterFeedArray(arr, cfg, isExploreEndpoint) {
                  if (!Array.isArray(arr) || arr.length === 0) return false;
                  var changed = false;
                  var out = [];
                  var sawDemarcator = false;
                  for (var i = 0; i < arr.length; i++) {
                    var item = arr[i];
                    var node = (item && item.node) ? item.node : item;
                    if (node && node.end_of_feed_demarcator) {
                      sawDemarcator = true;
                      out.push(item);
                      continue;
                    }
                    if (cfg.blockAds && isAdObject(node)) {
                      changed = true;
                      reportBlocked('ad');
                      continue;
                    }
                    if (cfg.blockShortForm && isClipsReelObject(node)) {
                      changed = true;
                      reportBlocked('shortform');
                      continue;
                    }
                    if (!isExploreEndpoint && cfg.blockSuggested && isSuggestedObject(node)) {
                      changed = true;
                      reportBlocked('suggested');
                      continue;
                    }
                    out.push(item);
                  }
                  if (!isExploreEndpoint) {
                    if (out.length === 0 && changed) {
                      homeHiddenInRow += arr.length;
                      if (homeHiddenInRow >= 4 || sawDemarcator) {
                        caughtUpDetected = true;
                        setTimeout(function() { upsertCaughtUpBanner(true); }, 120);
                      }
                      scheduleScrollNudge();
                    } else if (out.length > 0 && !sawDemarcator) {
                      homeHiddenInRow = 0;
                      homeVisibleKept += out.length;
                    }
                    if (sawDemarcator) {
                      caughtUpDetected = true;
                      setTimeout(function() { upsertCaughtUpBanner(true); }, 150);
                    }
                  }
                  if (changed) {
                    arr.length = 0;
                    for (var k = 0; k < out.length; k++) arr.push(out[k]);
                  }
                  return changed;
                }

                function filterInstagramPayload(json, urlStr, cfg) {
                  if (!json || typeof json !== 'object') return false;
                  var modified = false;
                  var isExploreEp = urlStr.indexOf('explore') !== -1 || urlStr.indexOf('discover') !== -1;

                  // 1. GraphQL Home Timeline
                  var tl = json.data && json.data.xdt_api__v1__feed__timeline__connection;
                  if (tl && Array.isArray(tl.edges)) {
                    if (filterFeedArray(tl.edges, cfg, false)) modified = true;
                  }

                  // 2. REST Home Timeline
                  if (Array.isArray(json.feed_items)) {
                    if (filterFeedArray(json.feed_items, cfg, false)) modified = true;
                  }

                  // 3. Explore sectional grid (keep normal photos, carousels, and ordinary non-Reel videos)
                  if (Array.isArray(json.sectional_items)) {
                    for (var s = 0; s < json.sectional_items.length; s++) {
                      var sec = json.sectional_items[s];
                      var lc = sec && sec.layout_content;
                      if (lc && Array.isArray(lc.medias)) {
                        if (filterFeedArray(lc.medias, cfg, true)) modified = true;
                      }
                      if (lc && lc.fill_items && Array.isArray(lc.fill_items)) {
                        if (filterFeedArray(lc.fill_items, cfg, true)) modified = true;
                      }
                    }
                  }

                  // 4. Kill Reels/Clips infinite pagination (including next-Reel fetches during single-Reel view!)
                  if (cfg.blockShortForm && json.data) {
                    var keys = Object.keys(json.data);
                    for (var k = 0; k < keys.length; k++) {
                      var key = keys[k];
                      if (/clips.*connection|reels.*connection|chaining/i.test(key)) {
                        var conn = json.data[key];
                        if (conn && Array.isArray(conn.edges) && conn.edges.length > 0) {
                          // If viewing a single permitted Reel, allow ONLY that exact shortcode's edge
                          var permitted = window.__flIgScope && window.__flIgScope.shortcode;
                          if (permitted) {
                            var matching = conn.edges.filter(function(edge) {
                              var m = edge && edge.node && (edge.node.media || edge.node);
                              return m && m.code && String(m.code).toLowerCase() === permitted.toLowerCase();
                            });
                            conn.edges = matching.slice(0, 1);
                          } else {
                            conn.edges = [];
                          }
                          if (conn.page_info) conn.page_info.has_next_page = false;
                          modified = true;
                        }
                      }
                    }
                  }

                  // 5. Kill REST /api/v1/clips/ next-Reel pagination while preserving single permitted item
                  if (cfg.blockShortForm && Array.isArray(json.items) && urlStr.indexOf('/clips/') !== -1) {
                    var allowedCode = window.__flIgScope && window.__flIgScope.shortcode;
                    if (allowedCode) {
                      var single = json.items.filter(function(it) {
                        var m = it && (it.media || it);
                        return m && m.code && String(m.code).toLowerCase() === allowedCode.toLowerCase();
                      });
                      if (single.length !== json.items.length || (json.paging_info && json.paging_info.more_available)) {
                        json.items = single.slice(0, 1);
                        if (json.paging_info) json.paging_info.more_available = false;
                        modified = true;
                      }
                    } else if (json.items.length > 0) {
                      json.items = [];
                      if (json.paging_info) json.paging_info.more_available = false;
                      modified = true;
                    }
                  }

                  return modified;
                }

                function isTargetApiUrl(urlStr) {
                  if (!urlStr) return false;
                  // NEVER touch the Stories tray so followed accounts' Stories always load cleanly!
                  if (urlStr.indexOf('reels_tray') !== -1 || urlStr.indexOf('stories_tray') !== -1) return false;
                  if (urlStr.indexOf('/direct_v2/') !== -1) return false;
                  return urlStr.indexOf('/graphql/query') !== -1 ||
                         urlStr.indexOf('/api/graphql') !== -1 ||
                         urlStr.indexOf('/api/v1/feed/timeline') !== -1 ||
                         urlStr.indexOf('/api/v1/discover/') !== -1 ||
                         urlStr.indexOf('/api/v1/clips/') !== -1;
                }

                function transformResponseText(bodyText, urlStr, cfg) {
                  if (!bodyText || bodyText.length < 2 || bodyText.length > 950000) return null;
                  var prefix = '';
                  var working = bodyText;
                  if (working.indexOf('for (;;);') === 0) {
                    prefix = 'for (;;);';
                    working = working.slice(9);
                  }
                  var trimmed = working.trim();
                  if (!trimmed) return null;
                  var first = trimmed.charAt(0);
                  if (first !== '{' && first !== '[') return null;

                  // Handle newline-delimited GraphQL JSON chunks cleanly without corrupting pagination
                  if (trimmed.indexOf('\n') !== -1 && first === '{') {
                    var lines = working.split('\n');
                    var anyModified = false;
                    var outLines = [];
                    for (var i = 0; i < lines.length; i++) {
                      var line = lines[i];
                      var lt = line.trim();
                      if (!lt || lt.charAt(0) !== '{') {
                        outLines.push(line);
                        continue;
                      }
                      try {
                        var chunk = JSON.parse(lt);
                        if (filterInstagramPayload(chunk, urlStr, cfg)) {
                          anyModified = true;
                          outLines.push(JSON.stringify(chunk));
                        } else {
                          outLines.push(line);
                        }
                      } catch (e) {
                        outLines.push(line);
                      }
                    }
                    return anyModified ? (prefix + outLines.join('\n')) : null;
                  }

                  try {
                    var parsed = JSON.parse(trimmed);
                    if (filterInstagramPayload(parsed, urlStr, cfg)) {
                      return prefix + JSON.stringify(parsed);
                    }
                  } catch (e) {}
                  return null;
                }

                if (window.fetch && !window.__flIgFetchPatched) {
                  window.__flIgFetchPatched = true;
                  var origFetch = window.fetch;
                  window.fetch = function(input, init) {
                    var urlStr = '';
                    try {
                      urlStr = (typeof input === 'string') ? input : (input && input.url) || '';
                    } catch (e) {}
                    var promise = origFetch.apply(this || window, arguments);
                    try {
                      if (!isTargetApiUrl(urlStr)) return promise;
                    } catch (e) {
                      return promise;
                    }
                    return promise.then(function(response) {
                      try {
                        if (!response || response.status !== 200) return response;
                        var ct = ((response.headers && response.headers.get('content-type')) || '').toLowerCase();
                        if (ct.indexOf('json') === -1 && ct.indexOf('javascript') === -1 && ct.indexOf('text/plain') === -1) {
                          return response;
                        }
                        if (ct.indexOf('event-stream') !== -1) return response;
                        return response.clone().text().then(function(bodyText) {
                          var updated = transformResponseText(bodyText, urlStr, window.__flIgCfg || initialCfg);
                          if (updated !== null) {
                            var cleanHeaders = new Headers(response.headers);
                            cleanHeaders.delete('content-length');
                            cleanHeaders.delete('content-encoding');
                            return new Response(updated, {
                              status: response.status,
                              statusText: response.statusText,
                              headers: cleanHeaders
                            });
                          }
                          return response;
                        }).catch(function() {
                          return response;
                        });
                      } catch (e) {
                        return response;
                      }
                    });
                  };
                }

                // Also intercept XMLHttpRequest (Instagram still uses XHR for some REST timeline fetches)
                if (window.XMLHttpRequest && !window.__flIgXhrPatched) {
                  window.__flIgXhrPatched = true;
                  var origOpen = XMLHttpRequest.prototype.open;
                  var origSend = XMLHttpRequest.prototype.send;
                  XMLHttpRequest.prototype.open = function(method, url) {
                    this.__flIgUrl = typeof url === 'string' ? url : '';
                    return origOpen.apply(this, arguments);
                  };
                  XMLHttpRequest.prototype.send = function() {
                    var xhr = this;
                    var u = xhr.__flIgUrl || '';
                    if (isTargetApiUrl(u)) {
                      xhr.addEventListener('readystatechange', function() {
                        try {
                          if (xhr.readyState === 4 && xhr.status === 200 &&
                              (!xhr.responseType || xhr.responseType === 'text')) {
                            var raw = xhr.responseText;
                            var updated = transformResponseText(raw, u, window.__flIgCfg || initialCfg);
                            if (updated !== null) {
                              Object.defineProperty(xhr, 'responseText', { value: updated, configurable: true });
                              Object.defineProperty(xhr, 'response', { value: updated, configurable: true });
                            }
                          }
                        } catch (e) {}
                      });
                    }
                    return origSend.apply(this, arguments);
                  };
                }

                // ==============================================================
                // LAYER 2: EXPLORE & FEED ELEMENT CLASSIFIERS (NO FALSE POSITIVES)
                // ==============================================================
                // Distinguishes explicit Reels/Clips from ordinary uploaded videos!
                function isExplicitReelTile(el) {
                  if (!el || el.nodeType !== 1) return false;
                  var a = el.closest ? el.closest('a') : null;
                  var href = (a && a.getAttribute('href')) || (el.getAttribute && el.getAttribute('href')) || '';
                  if (extractShortcode(href) || isGeneralReelsPath(href)) return true;
                  var box = a || el;
                  if (box.querySelector) {
                    // Deliberately excludes generic Video icons so ordinary non-Reel videos stay visible!
                    if (box.querySelector('svg[aria-label="Clip"], svg[aria-label="Reels"], svg[aria-label="Reel"]')) {
                      return true;
                    }
                    if (box.querySelector('a[href*="/reel/"], a[href*="/reels/"]')) {
                      return true;
                    }
                  }
                  return false;
                }

                function isSponsoredCard(card) {
                  if (!card || !card.querySelector) return false;
                  if (card.querySelector('a[href*="/ads/"], a[href*="ad_id="], [data-ad-preview]')) {
                    return true;
                  }
                  // Inspect ONLY header label nodes to avoid false positives on captions/comments
                  var spans = card.querySelectorAll('header span, header a');
                  var limit = Math.min(spans.length, 16);
                  for (var i = 0; i < limit; i++) {
                    var node = spans[i];
                    if (node.children && node.children.length > 0) continue;
                    var t = (node.textContent || '').trim();
                    if (t === 'Sponsored' || t === 'Paid partnership') {
                      return true;
                    }
                  }
                  return false;
                }

                function hasHeaderFollowButton(card) {
                  if (!card || !card.querySelectorAll) return false;
                  var candidates = card.querySelectorAll('header button, header [role="button"], button, [role="button"]');
                  var limit = Math.min(candidates.length, 20);
                  var cRect = card.getBoundingClientRect ? card.getBoundingClientRect() : null;
                  for (var i = 0; i < limit; i++) {
                    var el = candidates[i];
                    if (el.children && el.children.length > 2) continue;
                    var t = (el.textContent || '').trim();
                    if (t === 'Follow' || t === '• Follow' || t === 'फ़ॉलो करें' || t === 'Seguir' || t === 'Suivre') {
                      var rect = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                      var inHeader = !!(el.closest && el.closest('header'));
                      if (inHeader || !rect || !cRect || cRect.height === 0 || (rect.top - cRect.top) < 160) {
                        return true;
                      }
                    }
                  }
                  return false;
                }

                function isSuggestedCard(card) {
                  if (!card || !card.querySelectorAll) return false;
                  if (hasHeaderFollowButton(card)) return true;
                  var spans = card.querySelectorAll('span, h2, h3, div');
                  var limit = Math.min(spans.length, 28);
                  for (var i = 0; i < limit; i++) {
                    var node = spans[i];
                    if (node.children && node.children.length > 0) continue;
                    var t = (node.textContent || '').trim();
                    if (t === 'Suggested for you' || t === 'Suggested Posts' || t === 'Suggested posts' ||
                        t === 'Recommended for you' || t === 'People you may know' ||
                        t === 'Suggested accounts' || t === 'Suggested account' ||
                        t === 'Suggested for You' || t === 'Discover people' ||
                        t === 'Threads' || t === 'Because you watched' || t === 'Because you liked' ||
                        t === 'आपके लिए सुझाव' || t === 'Sugerido para ti' || t === 'Suggéré pour vous') {
                      return true;
                    }
                  }
                  return false;
                }

                function findFeedCardsIn(rootEl) {
                  var cards = [];
                  var seen = new Set();
                  if (rootEl.matches && rootEl.matches('article')) {
                    seen.add(rootEl);
                    cards.push(rootEl);
                  }
                  if (rootEl.querySelectorAll) {
                    rootEl.querySelectorAll('article').forEach(function(art) {
                      if (!seen.has(art)) {
                        seen.add(art);
                        cards.push(art);
                      }
                    });
                    // Fallback for newer div-based Instagram mobile web feed cards
                    rootEl.querySelectorAll('svg[aria-label="Like"], svg[aria-label="Unlike"]').forEach(function(svg) {
                      if (svg.closest && svg.closest('article')) return;
                      var cur = svg.parentElement;
                      var candidate = null;
                      for (var depth = 0; depth < 10 && cur && cur.tagName !== 'MAIN' && cur.tagName !== 'BODY'; depth++) {
                        if (isInStoriesTray(cur)) return;
                        var h = cur.offsetHeight || 0;
                        if (h > 220 && h < 2200 && cur.querySelector && cur.querySelector('img, video')) {
                          // Ensure we do not grab a wrapper holding multiple distinct posts
                          if (cur.querySelectorAll('svg[aria-label="Like"], svg[aria-label="Unlike"]').length <= 2) {
                            candidate = cur;
                          }
                        }
                        cur = cur.parentElement;
                      }
                      if (candidate && !seen.has(candidate)) {
                        seen.add(candidate);
                        cards.push(candidate);
                      }
                    });
                  }
                  return cards;
                }

                // True ONLY for embedded multi-Reel carousels/shelves (3+ distinct /reel/ links or explicit heading)
                function isReelsShelfCard(card) {
                  if (!card || !card.querySelectorAll) return false;
                  var reelLinks = card.querySelectorAll('a[href*="/reel/"], a[href*="/reels/"]');
                  if (reelLinks.length >= 3) return true;
                  var headings = card.querySelectorAll('span, h2, h3');
                  var limit = Math.min(headings.length, 12);
                  for (var i = 0; i < limit; i++) {
                    var h = headings[i];
                    if (h.children && h.children.length > 0) continue;
                    var txt = (h.textContent || '').trim();
                    if (txt === 'Suggested reels' || txt === 'Suggested Reels' || txt === 'Watch more reels') {
                      return true;
                    }
                  }
                  return false;
                }

                function hideCardSafely(el, type) {
                  if (!el || el.nodeType !== 1) return;
                  if (el.getAttribute('data-fl-hidden') === type) return;
                  // Never collapse cards already scrolled above the viewport (prevents jump-to-top snapping!)
                  try {
                    var rect = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                    if (rect && rect.bottom < 40) return;
                  } catch (e) {}
                  hideNode(el, type);
                }

                // Enforce no auto-advance & block switching to a second video inside single-Reel exception
                function lockSingleReelVideo(videoEl) {
                  if (!videoEl || videoEl.getAttribute('data-fl-single-locked') === '1') return;
                  videoEl.setAttribute('data-fl-single-locked', '1');
                  lockAncestorsOfVideo(videoEl);

                  function checkVideoIdentity() {
                    if (!isInSingleReelLock()) return;
                    var key = videoEl.currentSrc || videoEl.src || '';
                    if (!key) return;
                    if (!window.__flIgFirstVideoKey) {
                      window.__flIgFirstVideoKey = key;
                    } else if (window.__flIgFirstVideoKey !== key) {
                      triggerReelsBlockedOverlay('next_video');
                    }
                  }

                  videoEl.addEventListener('play', checkVideoIdentity, true);
                  videoEl.addEventListener('loadeddata', checkVideoIdentity, true);
                  videoEl.addEventListener('ended', function(e) {
                    if (isInSingleReelLock()) {
                      e.stopImmediatePropagation();
                      try { videoEl.pause(); } catch (err) {}
                    }
                  }, true);
                }

                // ==============================================================
                // LAYER 3: INCREMENTAL SUBTREE PROCESSOR (NO 350ms POLLING!)
                // ==============================================================
                function processSubtree(rootEl) {
                  if (!rootEl || rootEl.nodeType !== 1) return;
                  var cfg = window.__flIgCfg;
                  if (!cfg) return;
                  var path = (window.location.pathname || '/').toLowerCase();
                  var isDirect = path === '/direct' || path.indexOf('/direct/') === 0;
                  var isStories = path.indexOf('/stories/') === 0;
                  var isExplore = path === '/explore' || path.indexOf('/explore/') === 0;
                  var dialogReelOpen = hasVisibleDialogReel();
                  var isSingleReel = dialogReelOpen || document.documentElement.classList.contains('fl-ctx-single-reel');

                  // 1. Single-Reel playback & scroll-container lock (covers /reel/ AND DM modal dialogs!)
                  if (isSingleReel) {
                    syncReelLockState();
                    if (rootEl.tagName === 'VIDEO') lockSingleReelVideo(rootEl);
                    rootEl.querySelectorAll('video').forEach(lockSingleReelVideo);
                    return;
                  }

                  // 2. Ordinary Stories: never interfere with normal photo/video Story rendering!
                  if (isStories) {
                    return;
                  }

                  // 3. Direct Messages: watch for modal Reels opening, and only hide DM Reels in strict mode
                  if (isDirect) {
                    if (rootEl.querySelector && rootEl.querySelector('div[role="dialog"] video')) {
                      syncContextClasses();
                    }
                    if (cfg.blockSecondary) {
                      var dmReels = rootEl.querySelectorAll('a[href*="/reel/"], a[href*="/reels/"]');
                      dmReels.forEach(function(link) {
                        var bubble = link.closest('div[role="button"]') || link;
                        if (bubble && bubble.getAttribute('data-fl-dm-hidden') !== '1') {
                          bubble.setAttribute('data-fl-dm-hidden', '1');
                          hideNode(bubble, 'shortform');
                        }
                      });
                    }
                    return;
                  }

                  // 4. Global navigation & Profile Reels tab hiding
                  if (cfg.blockShortForm) {
                    var navReels = rootEl.querySelectorAll('a[href="/reels/"], a[href^="/reels/"], a[href$="/reels/"], [role="tab"][href*="/reels"]');
                    navReels.forEach(function(link) {
                      hideNode(link, 'shortform');
                    });
                  }

                  // 5. Explore tab: Posts, Carousels, and ordinary non-Reel videos ONLY
                  if (isExplore) {
                    var tiles = rootEl.matches('a[href]') ? [rootEl] : Array.prototype.slice.call(rootEl.querySelectorAll('a[href]'));
                    for (var t = 0; t < tiles.length; t++) {
                      var tile = tiles[t];
                      if (tile.getAttribute('data-fl-checked') === '1') continue;
                      tile.setAttribute('data-fl-checked', '1');
                      if (cfg.blockExplore && (tile.getAttribute('href') || '').indexOf('/p/') !== -1) {
                        hideNode(tile.parentElement || tile, 'shortform');
                      } else if (cfg.blockShortForm && isExplicitReelTile(tile)) {
                        hideNode(tile.parentElement || tile, 'shortform');
                      }
                    }
                    return;
                  }

                  // 6. Home / Feed cards (both <article> & div-based): followed posts + Stories ONLY!
                  if (isInStoriesTray(rootEl)) return;

                  // Detect "You're all caught up" divider so user gets a clean ZappFeed card instead of blank void
                  if (cfg.blockSuggested && rootEl.querySelectorAll) {
                    var labels = rootEl.querySelectorAll('span, h2, h3');
                    var lLimit = Math.min(labels.length, 40);
                    for (var li = 0; li < lLimit; li++) {
                      var ln = labels[li];
                      if (ln.children && ln.children.length > 0) continue;
                      var lt = (ln.textContent || '').trim();
                      if (lt === "You're all caught up" || lt === "You’re all caught up") {
                        caughtUpDetected = true;
                        upsertCaughtUpBanner(true);
                        break;
                      }
                    }
                  }

                  var hiddenBatch = 0;
                  var cards = findFeedCardsIn(rootEl);
                  for (var a = 0; a < cards.length; a++) {
                    var card = cards[a];
                    if (card.getAttribute('data-fl-hidden')) continue;
                    if (isInStoriesTray(card)) continue;

                    if (cfg.blockAds && isSponsoredCard(card)) {
                      hideCardSafely(card, 'ad');
                      hiddenBatch++;
                      continue;
                    }
                    if (cfg.blockShortForm && isReelsShelfCard(card)) {
                      hideCardSafely(card, 'shortform');
                      hiddenBatch++;
                      continue;
                    }
                    if (cfg.blockSuggested && isSuggestedCard(card)) {
                      hideCardSafely(card, 'suggested');
                      hiddenBatch++;
                      continue;
                    }
                    homeHiddenInRow = 0;
                    homeVisibleKept++;
                  }

                  // Hide standalone "Suggested for you" / follow-suggestion carousels (not inside <article>)
                  if (cfg.blockSuggested && rootEl.querySelectorAll) {
                    var sugHeadings = rootEl.querySelectorAll('span, h2, h3');
                    var sLimit = Math.min(sugHeadings.length, 30);
                    for (var si = 0; si < sLimit; si++) {
                      var sh = sugHeadings[si];
                      if (sh.children && sh.children.length > 0) continue;
                      if (sh.closest && (sh.closest('article') || isInStoriesTray(sh))) continue;
                      var st = (sh.textContent || '').trim();
                      if (st === 'Suggested for you' || st === 'Suggested Posts' || st === 'Suggested posts' ||
                          st === 'People you may know' || st === 'Suggested reels' || st === 'Watch more reels') {
                        var box = sh.parentElement;
                        for (var up = 0; up < 4 && box && box.tagName !== 'MAIN' && box.tagName !== 'BODY'; up++) {
                          if (box.querySelector && box.querySelector('a[href*="/see_all"], a[href*="/explore/people/"], button')) {
                            if (box.querySelectorAll('article').length === 0 && box.querySelectorAll('a[href*="/stories/"]').length <= 2) {
                              hideCardSafely(box, 'suggested');
                              hiddenBatch++;
                            }
                            break;
                          }
                          box = box.parentElement;
                        }
                      }
                    }
                  }

                  if (hiddenBatch >= 3) {
                    homeHiddenInRow += hiddenBatch;
                    scheduleScrollNudge();
                    if (homeHiddenInRow >= 5 && caughtUpDetected) {
                      upsertCaughtUpBanner(true);
                    }
                  }
                }

                // Coalesced incremental MutationObserver (processes ONLY newly added DOM nodes)
                var pendingNodes = new Set();
                var rafScheduled = false;
                function flushPendingNodes() {
                  rafScheduled = false;
                  var batch = Array.from(pendingNodes);
                  pendingNodes.clear();
                  for (var i = 0; i < batch.length; i++) {
                    if (batch[i] && batch[i].isConnected) {
                      processSubtree(batch[i]);
                    }
                  }
                }

                function scheduleNode(node) {
                  if (!node || node.nodeType !== 1) return;
                  pendingNodes.add(node);
                  if (!rafScheduled) {
                    rafScheduled = true;
                    (window.requestAnimationFrame || setTimeout)(flushPendingNodes, 16);
                  }
                }

                var observer = new MutationObserver(function(mutations) {
                  for (var i = 0; i < mutations.length; i++) {
                    var added = mutations[i].addedNodes;
                    if (!added || added.length === 0) continue;
                    for (var j = 0; j < added.length; j++) {
                      var n = added[j];
                      if (n.nodeType === 1) {
                        scheduleNode(n);
                      }
                    }
                  }
                });
                if (document.documentElement) {
                  observer.observe(document.documentElement, { childList: true, subtree: true });
                }

                // ==============================================================
                // LAYER 4: CAPTURE-PHASE CLICK, STORY/DM PERMIT & SCROLL LOCK
                // ==============================================================
                document.addEventListener('click', function(e) {
                  var cfg = window.__flIgCfg;
                  if (!cfg || !cfg.blockShortForm) return;
                  var target = e.target;
                  if (!target || !target.closest) return;

                  var path = (window.location.pathname || '/').toLowerCase();
                  var isDirect = path === '/direct' || path.indexOf('/direct/') === 0;
                  var isStories = path.indexOf('/stories/') === 0;

                  var anchor = target.closest('a[href]');
                  var href = anchor ? (anchor.getAttribute('href') || '') : '';
                  var shortcode = extractShortcode(href);

                  // A. Direct Message shared Reel tap -> grant single-item scroll-locked permit
                  if (isDirect) {
                    if (shortcode || isExplicitReelTile(target)) {
                      if (cfg.blockSecondary) {
                        e.preventDefault();
                        e.stopImmediatePropagation();
                        notifyRouteBlock('DM Reels blocked by ZappFeed');
                        return false;
                      }
                      if (shortcode) {
                        requestPermit('direct', shortcode, window.location.href);
                      }
                    }
                    return;
                  }

                  // B. Story interaction -> distinguish normal video Story vs embedded Reel/Reel link
                  if (isStories) {
                    var btn = target.closest('a, button, [role="button"]');
                    var btnText = btn ? (btn.textContent || '').trim().toLowerCase() : '';
                    var isStoryReelCta = !!shortcode ||
                      btnText === 'watch full reel' ||
                      btnText === 'view reel' ||
                      btnText === 'watch reel' ||
                      btnText === 'see reel';

                    if (isStoryReelCta) {
                      if (cfg.blockSecondary) {
                        e.preventDefault();
                        e.stopImmediatePropagation();
                        notifyRouteBlock('Story Reels blocked by ZappFeed');
                        return false;
                      }
                      if (shortcode) {
                        requestPermit('story', shortcode, window.location.href);
                      }
                    }
                    // Normal uploaded photo/video Story taps pass through untouched!
                    return;
                  }

                  // C. All other pages (Home, Explore, Profile, Notifications): block Reels taps cleanly
                  if (shortcode || isGeneralReelsPath(href) || isExplicitReelTile(target)) {
                    e.preventDefault();
                    e.stopPropagation();
                    e.stopImmediatePropagation();
                    notifyRouteBlock('Reels blocked by ZappFeed');
                    return false;
                  }
                }, true);

                // Hard-lock upward/downward swiping, pointer drags, wheel scrolling & scroll-snap
                // inside single-Reel viewing (/reel/, /reels/, or DM modal dialog <video>).
                var touchStartY = 0;
                var touchStartX = 0;
                var touchBlockedForGesture = false;
                var ptrStartY = 0;
                var ptrStartX = 0;
                var ptrActive = false;
                var lastScrollAnchorTop = -1;

                function isInSingleReelLock() {
                  var cfg = window.__flIgCfg;
                  if (!cfg || !cfg.blockShortForm) return false;
                  if (document.documentElement.classList.contains('fl-ctx-single-reel')) return true;
                  var p = (window.location.pathname || '').toLowerCase();
                  if (extractShortcode(p)) return true;
                  return hasVisibleDialogReel();
                }

                document.addEventListener('touchstart', function(e) {
                  if (!e.touches || e.touches.length === 0) return;
                  touchStartY = e.touches[0].clientY;
                  touchStartX = e.touches[0].clientX;
                  touchBlockedForGesture = false;
                }, { capture: true, passive: true });

                document.addEventListener('touchmove', function(e) {
                  if (!isInSingleReelLock()) return;
                  if (!e.touches || e.touches.length === 0) return;
                  var dy = Math.abs(e.touches[0].clientY - touchStartY);
                  var dx = Math.abs(e.touches[0].clientX - touchStartX);
                  if (dy > 8 && dy >= dx) {
                    e.preventDefault();
                    e.stopPropagation();
                    if (dy > 36 && !touchBlockedForGesture) {
                      touchBlockedForGesture = true;
                      triggerReelsBlockedOverlay('swipe');
                    }
                  }
                }, { capture: true, passive: false });

                document.addEventListener('touchend', function(e) {
                  if (!isInSingleReelLock()) return;
                  if (touchBlockedForGesture) return;
                  if (!e.changedTouches || e.changedTouches.length === 0) return;
                  var dy = Math.abs(e.changedTouches[0].clientY - touchStartY);
                  var dx = Math.abs(e.changedTouches[0].clientX - touchStartX);
                  if (dy > 36 && dy >= dx) {
                    triggerReelsBlockedOverlay('swipe');
                  }
                }, { capture: true, passive: true });

                document.addEventListener('pointerdown', function(e) {
                  if (!isInSingleReelLock()) { ptrActive = false; return; }
                  ptrStartY = e.clientY;
                  ptrStartX = e.clientX;
                  ptrActive = true;
                }, { capture: true, passive: true });

                document.addEventListener('pointermove', function(e) {
                  if (!ptrActive || !isInSingleReelLock()) return;
                  var dy = Math.abs(e.clientY - ptrStartY);
                  var dx = Math.abs(e.clientX - ptrStartX);
                  if (dy > 42 && dy >= dx) {
                    ptrActive = false;
                    e.preventDefault();
                    e.stopPropagation();
                    triggerReelsBlockedOverlay('pointer');
                  }
                }, { capture: true, passive: false });

                document.addEventListener('pointerup', function() {
                  ptrActive = false;
                }, { capture: true, passive: true });

                document.addEventListener('wheel', function(e) {
                  if (!isInSingleReelLock()) return;
                  if (Math.abs(e.deltaY) > 0) {
                    e.preventDefault();
                    e.stopPropagation();
                    if (Math.abs(e.deltaY) > 18) {
                      triggerReelsBlockedOverlay('wheel');
                    }
                  }
                }, { capture: true, passive: false });

                document.addEventListener('scroll', function(e) {
                  if (!isInSingleReelLock()) {
                    lastScrollAnchorTop = -1;
                    return;
                  }
                  var target = e.target;
                  var top = (target && typeof target.scrollTop === 'number') ? target.scrollTop : (window.scrollY || 0);
                  if (lastScrollAnchorTop < 0) {
                    lastScrollAnchorTop = top;
                    return;
                  }
                  if (Math.abs(top - lastScrollAnchorTop) > 40) {
                    triggerReelsBlockedOverlay('scroll');
                  }
                }, { capture: true, passive: true });

                document.addEventListener('keydown', function(e) {
                  if (!isInSingleReelLock()) return;
                  if (e.key === 'ArrowDown' || e.key === 'ArrowUp' || e.key === 'PageDown' || e.key === 'PageUp' || e.key === 'j' || e.key === 'k') {
                    e.preventDefault();
                    e.stopPropagation();
                    triggerReelsBlockedOverlay('key');
                  }
                }, true);

                // Capture-phase video play detector: catches ANY DM/Reel overlay player regardless of DOM wrapper
                document.addEventListener('play', function(e) {
                  var cfg = window.__flIgCfg;
                  if (!cfg || !cfg.blockShortForm) return;
                  var v = e.target;
                  if (!v || v.tagName !== 'VIDEO') return;
                  var path = (window.location.pathname || '/').toLowerCase();
                  var isHome = path === '/' || path === '';
                  var isExplore = path === '/explore' || path.indexOf('/explore/') === 0;
                  var isStories = path.indexOf('/stories/') === 0;
                  if (isHome || isExplore || isStories) return;

                  var sc = extractShortcode(path);
                  var isDm = path === '/direct' || path.indexOf('/direct/') === 0;
                  var rect = v.getBoundingClientRect ? v.getBoundingClientRect() : null;
                  var vh = window.innerHeight || 700;
                  var vw = window.innerWidth || 360;
                  var isTallPlayer = !!(rect && rect.height >= vh * 0.48 && rect.width >= vw * 0.55);

                  if (sc || (isDm && (isTallPlayer || hasVisibleDialogReel()))) {
                    var key = v.currentSrc || v.src || '';
                    if (isDm && !window.__flIgBlockedReturnUrl) {
                      window.__flIgBlockedReturnUrl = window.location.href;
                    }
                    document.documentElement.classList.add('fl-ctx-single-reel');
                    lockSingleReelVideo(v);
                    syncReelLockState();
                    if (key) {
                      if (!window.__flIgFirstVideoKey) {
                        window.__flIgFirstVideoKey = key;
                      } else if (window.__flIgFirstVideoKey !== key) {
                        triggerReelsBlockedOverlay('next_video');
                      }
                    }
                  }
                }, true);

                // ==============================================================
                // LAYER 5: EVENT-DRIVEN SPA ROUTE GUARD (ZERO POLLING)
                // ==============================================================
                var lastKnownDirectUrl = null;
                function onRouteChanged() {
                  var cfg = window.__flIgCfg;
                  var prevRoot = document.documentElement;
                  var wasDirect = !!(prevRoot && prevRoot.classList.contains('fl-ctx-direct'));
                  syncContextClasses();
                  if (!cfg || !cfg.blockShortForm) return;

                  var path = (window.location.pathname || '/').toLowerCase();
                  if (path !== '/' && path !== '') {
                    upsertCaughtUpBanner(false);
                  }
                  if (path === '/direct' || path.indexOf('/direct/') === 0) {
                    lastKnownDirectUrl = window.location.href;
                    window.__flIgBlockedReturnUrl = window.location.href;
                  }
                  if (isGeneralReelsPath(path)) {
                    triggerReelsBlockedOverlay('reels_feed');
                    return;
                  }
                  var sc = extractShortcode(path);
                  if (sc) {
                    var scope = window.__flIgScope;
                    var permitted = scope && scope.shortcode && scope.shortcode.toLowerCase() === sc.toLowerCase();
                    // If user just tapped a friend-sent Reel inside DM whose DOM lacked an <a href>, grant single-item permit once
                    if (!permitted && !cfg.blockSecondary && wasDirect && !(scope && scope.shortcode)) {
                      var retUrl = lastKnownDirectUrl || window.__flIgBlockedReturnUrl || 'https://www.instagram.com/direct/inbox/';
                      requestPermit('direct', sc, retUrl);
                      window.__flIgBlockedReturnUrl = retUrl;
                      permitted = true;
                    }
                    if (!permitted || cfg.blockSecondary) {
                      triggerReelsBlockedOverlay('next_reel');
                      return;
                    }
                    lastScrollAnchorTop = -1;
                    syncContextClasses();
                    if (document.body) processSubtree(document.body);
                  } else {
                    lastScrollAnchorTop = -1;
                  }
                }

                var origPush = history.pushState;
                var origReplace = history.replaceState;
                history.pushState = function() {
                  var res = origPush.apply(this, arguments);
                  try { onRouteChanged(); } catch (e) {}
                  return res;
                };
                history.replaceState = function() {
                  var res = origReplace.apply(this, arguments);
                  try { onRouteChanged(); } catch (e) {}
                  return res;
                };
                window.addEventListener('popstate', function() {
                  try { onRouteChanged(); } catch (e) {}
                });

                // Expose lightweight live config updater (avoids re-injecting full script on toggles)
                window.__flIgUpdateConfig = function(newCfg, newCss) {
                  window.__flIgCfg = newCfg;
                  applyStyle(newCss);
                  if (!newCfg.blockAds) restoreHidden('ad');
                  if (!newCfg.blockSuggested) {
                    restoreHidden('suggested');
                    caughtUpDetected = false;
                    upsertCaughtUpBanner(false);
                  }
                  if (!newCfg.blockShortForm) restoreHidden('shortform');
                  syncContextClasses();
                  if (document.body) processSubtree(document.body);
                };

                // Initial pass on currently mounted DOM
                syncContextClasses();
                if (document.body) {
                  processSubtree(document.body);
                }
              } catch (err) {}
            })();
        """.trimIndent()
    }

    internal fun buildCss(rule: PlatformRuleEntity): String {
        val rules = mutableListOf<String>()
        if (rule.blockShortForm) {
            rules += """
                a[href="/reels/"],
                a[href^="/reels/"],
                a[href$="/reels/"],
                [role="tab"]:has(a[href$="/reels/"]),
                a:has(svg[aria-label="Reels"]),
                html.fl-ctx-explore a[href^="/reel/"],
                html.fl-ctx-explore a:has(svg[aria-label="Clip"]) {
                    display: none !important;
                }
                .fl-reel-scroll-locked {
                    overflow: hidden !important;
                    overflow-y: hidden !important;
                    overscroll-behavior: none !important;
                    scroll-snap-type: none !important;
                    touch-action: none !important;
                }
                html.fl-ctx-single-reel,
                html.fl-ctx-single-reel body,
                html.fl-ctx-single-reel main {
                    overflow: hidden !important;
                    overscroll-behavior: none !important;
                    scroll-snap-type: none !important;
                    touch-action: none !important;
                }
            """.trimIndent()
        }
        if (rule.blockSecondary) {
            rules += """
                html.fl-ctx-direct.fl-strict-dm a[href*="/reel/"],
                html.fl-ctx-direct.fl-strict-dm a[href*="/reels/"] {
                    display: none !important;
                }
            """.trimIndent()
        }
        if (rule.blockAds) {
            rules += """
                [data-ad-preview],
                article:has(a[href*="/ads/"]),
                article:has(a[href*="ad_id="]) {
                    display: none !important;
                }
            """.trimIndent()
        }
        if (rule.blockExploreOrSearch) {
            rules += """
                html.fl-ctx-explore main a[href*="/p/"]:has(img),
                html.fl-ctx-explore main a[href*="/reel/"] {
                    display: none !important;
                }
            """.trimIndent()
        }
        return rules.joinToString("\n")
    }

    private fun configJson(rule: PlatformRuleEntity): String = """
        {
          "platform": "instagram",
          "blockShortForm": ${rule.blockShortForm},
          "blockExplore": ${rule.blockExploreOrSearch},
          "blockAds": ${rule.blockAds},
          "blockSuggested": ${rule.blockSuggested},
          "blockSecondary": ${rule.blockSecondary},
          "extra": ${rule.extraSettingEnabled}
        }
    """.trimIndent()

    private fun escapeTemplateLiteral(text: String): String = text
        .replace("\\", "\\\\")
        .replace("`", "\\`")
        .replace("$", "\\$")

    /**
     * Pure-Kotlin JS string literal serializer (safe for both Android runtime and pure JVM unit tests
     * where android.jar's org.json.JSONObject.quote is unmocked).
     */
    internal fun jsQuote(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\'' -> sb.append("\\'")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\u2028' -> sb.append("\\u2028")
                '\u2029' -> sb.append("\\u2029")
                '<' -> sb.append("\\u003c")
                '>' -> sb.append("\\u003e")
                else -> if (ch.code < 0x20) {
                    sb.append(String.format("\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }
}
