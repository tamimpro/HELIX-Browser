package com.example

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
    fun defaultSearchEngineIsGoogle() {
        val defaults = BrowserSettings()
        assertEquals(SearchEnginePreset.GOOGLE, defaults.searchEngine)
        assertEquals("https://www.google.com/search?q=%s", defaults.searchEngine.searchUrlTemplate)
        assertFalse(defaults.animatedStarfield)
    }

    @Test
    fun pinnedChromiumMetadataMatchesExpectedStableRelease() {
        assertEquals("159.0.8154.58", BuildConfig.PINNED_CHROMIUM_VERSION)
        assertEquals("refs/branch-heads/8154", BuildConfig.PINNED_CHROMIUM_BRANCH)
        assertEquals("5abc82b75a12aba2070f008c93349d463e81dc10", BuildConfig.PINNED_CHROMIUM_BASE_COMMIT)
        assertEquals("android_system_webview", BuildConfig.ENGINE_FLAVOR)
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
}
