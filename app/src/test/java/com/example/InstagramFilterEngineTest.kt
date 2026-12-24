package com.example

import com.example.data.local.PlatformRuleEntity
import com.example.domain.InstagramFilterEngine
import com.example.domain.InstagramReelGuard
import com.example.domain.InstagramReelOrigin
import com.example.domain.UrlDecision
import com.example.model.SocialPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramFilterEngineTest {

    private val defaultIgRule = PlatformRuleEntity.defaultFor(SocialPlatform.INSTAGRAM)

    @Test
    fun defaultInstagramRule_enablesFollowedOnlyAndSingleDmReel() {
        assertTrue(defaultIgRule.blockShortForm)
        assertTrue(defaultIgRule.blockSuggested)
        assertTrue(defaultIgRule.blockAds)
        assertFalse(defaultIgRule.blockSecondary)
    }

    @Test
    fun dmSharedReel_allowsSingleItemThenBlocksNextReelAndReturnsToChat() {
        val guard = InstagramReelGuard()
        val dmUrl = "https://www.instagram.com/direct/t/1234567890/"
        guard.onVisitedUrl(dmUrl)

        val granted = guard.grantScopedPermit(
            origin = InstagramReelOrigin.DIRECT_MESSAGE,
            shortcode = "ReelOne123",
            returnUrl = dmUrl,
            rule = defaultIgRule
        )
        assertTrue(granted)

        val firstDecision = guard.evaluateNavigation("https://www.instagram.com/reel/ReelOne123/", defaultIgRule)
        assertTrue(firstDecision is UrlDecision.Allow)

        val nextDecision = guard.evaluateNavigation("https://www.instagram.com/reel/ReelTwo456/", defaultIgRule)
        assertTrue(nextDecision is UrlDecision.BlockAndGoHome)
        assertEquals(dmUrl, (nextDecision as UrlDecision.BlockAndGoHome).homeUrl)
    }

    @Test
    fun strictSecondaryBlock_blocksEvenDmSharedReels() {
        val guard = InstagramReelGuard()
        val strictRule = defaultIgRule.copy(blockSecondary = true)
        val dmUrl = "https://www.instagram.com/direct/t/999/"
        guard.onVisitedUrl(dmUrl)

        assertFalse(
            guard.grantScopedPermit(InstagramReelOrigin.DIRECT_MESSAGE, "ReelOne123", dmUrl, strictRule)
        )
        val decision = guard.evaluateNavigation("https://www.instagram.com/reel/ReelOne123/", strictRule)
        assertTrue(decision is UrlDecision.BlockAndGoHome)
    }

    @Test
    fun storiesTrayAndNormalStories_areNeverBlocked() {
        assertFalse(
            InstagramFilterEngine.shouldBlockNetworkRequest(
                rawUrl = "https://www.instagram.com/api/v1/feed/reels_tray/",
                isForMainFrame = false,
                rule = defaultIgRule
            )
        )
        assertTrue(
            InstagramFilterEngine.evaluateUrl(
                "https://www.instagram.com/stories/friend_user/123456/",
                defaultIgRule
            ) is UrlDecision.Allow
        )
    }
}
