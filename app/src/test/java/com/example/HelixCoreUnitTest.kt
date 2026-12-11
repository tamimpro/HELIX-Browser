package com.example

import com.example.browser.BrowserEngineManager
import com.example.data.local.AdBlockRuleEntity
import com.example.data.model.BrowserSettings
import com.example.privacy.AdBlockEngine
import com.example.privacy.BlockCategory
import com.example.ui.components.PureKotlinQrEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HelixCoreUnitTest {

    @Test
    fun qrEncoderGeneratesValidFinderMatrix() {
        val matrix = PureKotlinQrEncoder.encode("https://stellarium-web.org")
        assertTrue(matrix.size >= 21)
        assertEquals(matrix.size, matrix[0].size)
        // Top-left finder pattern corner must be dark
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
