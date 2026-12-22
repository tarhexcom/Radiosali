package com.radiosali.app

import com.radiosali.app.data.local.ResumeRules
import com.radiosali.app.domain.model.PlayableKind
import com.radiosali.app.domain.util.ShareAndDeepLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StepOneHelpersTest {

    @Test
    fun resumeRules_tracksOnlySpokenContent() {
        assertTrue(ResumeRules.isTrackable(PlayableKind.PODCAST))
        assertTrue(ResumeRules.isTrackable(PlayableKind.AUDIOBOOK))
        assertFalse(ResumeRules.isTrackable(PlayableKind.TRACK))
        assertFalse(ResumeRules.isTrackable(PlayableKind.LIVE))
        assertFalse(ResumeRules.isTrackable(PlayableKind.AD))
    }

    @Test
    fun resumeRules_persistsMidwayAndClearsNearStartOrEnd() {
        assertFalse(ResumeRules.shouldKeepPosition(2.0, 600.0))
        assertTrue(ResumeRules.shouldKeepPosition(120.0, 600.0))
        assertFalse(ResumeRules.shouldKeepPosition(595.0, 600.0))
        assertTrue(ResumeRules.shouldKeepPosition(45.0, 0.0))
    }

    @Test
    fun resumeRules_formatsRemainingPersianLabels() {
        assertEquals("8 دقیقه مانده", ResumeRules.formatRemainingLabel(120.0, 600.0))
        assertEquals("1 ساعت و 5 دقیقه مانده", ResumeRules.formatRemainingLabel(0.0, 3900.0))
    }

    @Test
    fun deepLinks_parsesQueryAndPathFormats() {
        val fromCustom = ShareAndDeepLinks.parseDeepLinkUriString("radiosali://detail?type=playlist&slug=kdymy&title=قدیمی")
        assertNotNull(fromCustom)
        assertEquals("playlist", fromCustom?.type)
        assertEquals("kdymy", fromCustom?.slug)

        val fromHttpsQuery = ShareAndDeepLinks.parseDeepLinkUriString("https://radiosali.app/?type=artist&slug=homayoun")
        assertNotNull(fromHttpsQuery)
        assertEquals("artist", fromHttpsQuery?.type)
        assertEquals("homayoun", fromHttpsQuery?.slug)

        val fromPath = ShareAndDeepLinks.parseDeepLinkUriString("https://radiosali.app/podcast/my-show")
        assertNotNull(fromPath)
        assertEquals("podcast", fromPath?.type)
        assertEquals("my-show", fromPath?.slug)

        assertNull(ShareAndDeepLinks.parseDeepLinkUriString("https://example.com/?type=playlist&slug=x"))
        assertNull(ShareAndDeepLinks.parseDeepLinkUriString("radiosali://detail?type=unknown&slug=x"))
    }
}
