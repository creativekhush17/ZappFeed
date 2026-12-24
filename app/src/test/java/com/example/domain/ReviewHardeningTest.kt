package com.example.domain

import com.example.data.local.PlatformRuleEntity
import com.example.model.SocialPlatform
import com.example.notifications.BedtimeReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ReviewHardeningTest {

    @Test
    fun `detectFromUrl rejects spoofed phishing links and invalid schemes`() {
        assertNull(SocialPlatform.detectFromUrl("https://evil-site.com/?ref=instagram.com"))
        assertNull(SocialPlatform.detectFromUrl("https://notinstagram.com/p/123"))
        assertNull(SocialPlatform.detectFromUrl("https://fake-youtube.com.evil.org/watch?v=1"))
        assertNull(SocialPlatform.detectFromUrl("javascript:alert('instagram.com')"))
        assertNull(SocialPlatform.detectFromUrl("file:///instagram.com"))

        assertEquals(SocialPlatform.INSTAGRAM, SocialPlatform.detectFromUrl("https://www.instagram.com/p/Abc123/"))
        assertEquals(SocialPlatform.YOUTUBE, SocialPlatform.detectFromUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(SocialPlatform.SNAPCHAT, SocialPlatform.detectFromUrl("https://web.snapchat.com/"))
        assertEquals(SocialPlatform.X, SocialPlatform.detectFromUrl("https://mobile.x.com/home"))
    }

    @Test
    fun `isAllowedWebHost allows platform and auth hosts while blocking external sites`() {
        assertTrue(SocialPlatform.INSTAGRAM.isAllowedWebHost("https://www.instagram.com/accounts/login/"))
        assertTrue(SocialPlatform.YOUTUBE.isAllowedWebHost("https://accounts.google.com/signin"))
        assertTrue(SocialPlatform.INSTAGRAM.isAllowedWebHost("https://scontent.cdninstagram.com/v/photo.jpg"))
        assertFalse(SocialPlatform.INSTAGRAM.isAllowedWebHost("https://unknown-external.example.com/offer"))
        assertFalse(SocialPlatform.INSTAGRAM.isAllowedWebHost("javascript:void(0)"))
    }

    @Test
    fun `availableLanguages hides partially translated languages`() {
        assertEquals(
            listOf(AppLanguage.EN, AppLanguage.HI, AppLanguage.HINGLISH),
            AppLanguage.availableLanguages
        )
    }

    @Test
    fun `bedtime reminder handles midnight wraparound and schedules next day when passed`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 24, 23, 50, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Bedtime 00:15 (15 mins) minus 30 min buffer => 23:45 (already passed at 23:50) -> next day 23:45
        val triggerMillis = BedtimeReminderScheduler.computeNextTriggerMillis(
            nowMillis = nowCal.timeInMillis,
            bedtimeMinutes = 15,
            bufferMinutes = 30
        )
        val outCal = Calendar.getInstance().apply { timeInMillis = triggerMillis }
        assertEquals(25, outCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(23, outCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(45, outCal.get(Calendar.MINUTE))
    }

    @Test
    fun `platform filter messages use ZappFeed branding instead of FocusLite`() {
        val ytRule = PlatformRuleEntity.defaultFor(SocialPlatform.YOUTUBE).copy(extraSettingEnabled = false)
        val ytDecision = PlatformFilterEngine.evaluateUrl(SocialPlatform.YOUTUBE, "https://m.youtube.com/shorts/abc", ytRule)
        assertTrue((ytDecision as UrlDecision.BlockAndGoHome).toastMessage.contains("ZappFeed"))
        assertFalse(ytDecision.toastMessage.contains("FocusLite"))

        val script = PlatformFilterEngine.buildInjectionScript(SocialPlatform.YOUTUBE, ytRule)
        assertFalse(script.contains("by FocusLite"))
        assertTrue(script.contains("by ZappFeed"))
    }
}
