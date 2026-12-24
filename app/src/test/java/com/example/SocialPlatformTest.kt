package com.example

import com.example.model.SocialPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SocialPlatformTest {

    @Test
    fun detectFromUrl_matchesValidPlatformHosts() {
        assertEquals(SocialPlatform.INSTAGRAM, SocialPlatform.detectFromUrl("https://www.instagram.com/reel/ABC123/"))
        assertEquals(SocialPlatform.INSTAGRAM, SocialPlatform.detectFromUrl("https://instagr.am/p/XYZ"))
        assertEquals(SocialPlatform.YOUTUBE, SocialPlatform.detectFromUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(SocialPlatform.SNAPCHAT, SocialPlatform.detectFromUrl("https://web.snapchat.com/"))
        assertEquals(SocialPlatform.X, SocialPlatform.detectFromUrl("https://x.com/home"))
    }

    @Test
    fun detectFromUrl_rejectsSpoofedQueryAndSubdomainBypass() {
        assertNull(SocialPlatform.detectFromUrl("https://evil.example.com/?next=instagram.com"))
        assertNull(SocialPlatform.detectFromUrl("https://instagram.com.evil.example.com/login"))
        assertNull(SocialPlatform.detectFromUrl("javascript:alert('instagram.com')"))
        assertNull(SocialPlatform.detectFromUrl("https://notyoutube.com/watch?v=1"))
    }

    @Test
    fun isPrimaryOrigin_restrictsToPlatformDomains() {
        assertTrue(SocialPlatform.INSTAGRAM.isPrimaryOrigin("https://www.instagram.com/"))
        assertFalse(SocialPlatform.INSTAGRAM.isPrimaryOrigin("https://evil.example.com/"))
        assertTrue(SocialPlatform.SNAPCHAT.isPrimaryOrigin("https://web.snapchat.com/"))
        assertFalse(SocialPlatform.SNAPCHAT.isPrimaryOrigin("https://sc-cdn.net/"))
    }

    @Test
    fun extractUrlFromSharedText_stripsTrailingPunctuation() {
        val shared = "Check this out https://www.instagram.com/reel/Cx12345/?igsh=abc)."
        assertEquals(
            "https://www.instagram.com/reel/Cx12345/?igsh=abc",
            SocialPlatform.extractUrlFromSharedText(shared)
        )
    }
}
