package com.example

import com.example.core.SafeCall
import com.example.data.local.AdBlockRuleEntity
import com.example.data.model.BrowserSettings
import com.example.data.model.SearchEnginePreset
import com.example.privacy.AdBlockEngine
import com.example.privacy.BlockCategory
import com.example.ui.components.PureKotlinQrEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HelixCoreUnitTest {

    @Test
    fun defaultSearchEngineIsDuckDuckGo() {
        val defaults = BrowserSettings()
        assertEquals(SearchEnginePreset.DUCKDUCKGO, defaults.searchEngine)
        assertEquals("https://duckduckgo.com/?q=%s", defaults.searchEngine.searchUrlTemplate)
        assertFalse(defaults.animatedStarfield)
    }

    @Test
    fun geckoviewEngineMetadataIsPinned() {
        assertEquals("162.0.20261204170453", BuildConfig.GECKOVIEW_VERSION)
        assertEquals("geckoview", BuildConfig.ENGINE_FLAVOR)
        assertEquals("geckoview-dev", BuildConfig.BUILD_CHANNEL)
    }

    @Test
    fun privacyDefaultsAreStrict() {
        val defaults = BrowserSettings()
        assertTrue(defaults.trackerBlockEnabled)
        assertTrue(defaults.httpsFirstEnabled)
        assertTrue(defaults.blockThirdPartyCookies)
        assertTrue(defaults.fingerprintingHardening)
        assertEquals(
            com.example.data.model.DohProvider.CLOUDFLARE,
            defaults.dohProvider
        )
    }

    @Test
    fun resolveInputBuildsSearchAndDomainUrls() {
        assertEquals(
            "https://example.com/page",
            com.example.browser.BrowserEngineManager.resolveInputToUrl(
                "example.com/page", "https://duckduckgo.com/?q=%s", true
            )
        )
        assertEquals(
            "https://duckduckgo.com/?q=hello%20world",
            com.example.browser.BrowserEngineManager.resolveInputToUrl(
                "hello world", "https://duckduckgo.com/?q=%s", true
            )
        )
    }

    @Test
    fun qrEncoderGeneratesValidFinderMatrix() {
        val matrix = PureKotlinQrEncoder.encode("https://www.google.com")
        assertTrue(matrix.size >= 21)
        assertEquals(matrix.size, matrix[0].size)
        assertTrue(matrix[0][0])
        assertTrue(matrix[6][6])
        assertFalse(matrix[1][1])
    }

    @Test
    fun adBlockEngineAllowlistOverridesBlocking() {
        val engine = AdBlockEngine()
        engine.updateSettings(BrowserSettings(adBlockEnabled = true, trackerBlockEnabled = true))
        engine.updateUserRules(listOf(AdBlockRuleEntity(pattern = "example.com", isAllowlist = true)))
        assertTrue(engine.isHostAllowlisted("example.com"))
        assertTrue(engine.isHostAllowlisted("www.example.com"))
        assertFalse(engine.isHostAllowlisted("other.org"))
    }

    @Test
    fun adBlockDomainConstantsContainKnownAdAndTrackerHosts() {
        assertTrue(AdBlockEngine.AD_DOMAINS.contains("doubleclick.net"))
        assertTrue(AdBlockEngine.TRACKER_DOMAINS.contains("google-analytics.com"))
        assertTrue(AdBlockEngine.MALWARE_DOMAINS.contains("coinhive.com"))
        assertEquals(BlockCategory.AD, BlockCategory.valueOf("AD"))
    }

    @Test
    fun safeCallSwallowsFailuresAndReturnsFallback() {
        assertEquals(7, SafeCall.safeCall("test", 7) { throw RuntimeException("boom") })
        assertEquals(3, SafeCall.safeCall("test", 7) { 3 })
        assertFalse(SafeCall.safeRun("test") { throw IllegalStateException("boom") })
        assertTrue(SafeCall.safeRun("test") { })
    }

    @Test
    fun fileNamesAndUrlsAreValidated() {
        assertEquals("evil.apk", SafeCall.sanitizeFileName("../../evil.apk"))
        assertEquals("helix-download", SafeCall.sanitizeFileName("..."))
        assertEquals("report.pdf", SafeCall.sanitizeFileName("report.pdf"))
        assertTrue(SafeCall.isSafeWebUrl("https://example.com"))
        assertTrue(SafeCall.isSafeWebUrl("http://example.com"))
        assertFalse(SafeCall.isSafeWebUrl("javascript:alert(1)"))
        assertFalse(SafeCall.isSafeWebUrl("file:///etc/passwd"))
        assertFalse(SafeCall.isSafeWebUrl(null))
    }
}
