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
    fun defaultSearchEngineIsGoogle() {
        val defaults = BrowserSettings()
        assertEquals(SearchEnginePreset.GOOGLE, defaults.searchEngine)
        assertEquals("https://www.google.com/search?q=%s", defaults.searchEngine.searchUrlTemplate)
        assertFalse(defaults.animatedStarfield)
    }

    @Test
    fun privacyLevelMappingIsBalancedByDefault() {
        val defaults = BrowserSettings()
        assertEquals(com.example.data.model.PrivacyLevel.BALANCED, defaults.privacyLevel)
        // WebRTC is off by default in both levels, so sites cannot use
        // peer connections to reveal another IP address.
        assertFalse(defaults.webRtcEnabled)
        val balanced = com.example.data.model.privacyPrefsFor(
            com.example.data.model.PrivacyLevel.BALANCED, webRtcEnabled = false
        )
        // Balanced looks like a normal phone: no timezone spoof, natural
        // canvas, and WebRTC fully disabled.
        assertFalse(balanced.resistFingerprinting)
        assertTrue(balanced.resistFingerprintingPrivate)
        assertTrue(balanced.fingerprintingProtection)
        assertFalse(balanced.webRtcEnabled)
        assertTrue(balanced.webRtcObfuscateHostAddresses)
        assertTrue(balanced.webRtcDefaultAddressOnly)
        assertTrue(balanced.webRtcNoHost)
        val strict = com.example.data.model.privacyPrefsFor(
            com.example.data.model.PrivacyLevel.STRICT, webRtcEnabled = false
        )
        assertTrue(strict.resistFingerprinting)
        assertFalse(strict.webRtcEnabled)
        assertTrue(strict.webRtcNoHost)
        assertTrue(strict.webRtcObfuscateHostAddresses)
        // Opting in for video calls enables peer connections but keeps
        // host obfuscation; Strict still removes host candidates.
        val balancedCalls = com.example.data.model.privacyPrefsFor(
            com.example.data.model.PrivacyLevel.BALANCED, webRtcEnabled = true
        )
        assertTrue(balancedCalls.webRtcEnabled)
        assertTrue(balancedCalls.webRtcObfuscateHostAddresses)
        assertFalse(balancedCalls.webRtcNoHost)
        val strictCalls = com.example.data.model.privacyPrefsFor(
            com.example.data.model.PrivacyLevel.STRICT, webRtcEnabled = true
        )
        assertTrue(strictCalls.webRtcEnabled)
        assertTrue(strictCalls.webRtcNoHost)
    }

    @Test
    fun youTubeUrlsAreDetected() {
        assertTrue(com.example.data.model.isYouTubeUrl("https://m.youtube.com/watch?v=abc"))
        assertTrue(com.example.data.model.isYouTubeUrl("https://www.youtube.com"))
        assertTrue(com.example.data.model.isYouTubeUrl("https://youtu.be/abc"))
        assertTrue(com.example.data.model.isYouTubeUrl(com.example.data.model.YOUTUBE_URL))
        assertFalse(com.example.data.model.isYouTubeUrl("https://example.com/youtube.com"))
        assertFalse(com.example.data.model.isYouTubeUrl("https://notyoutube.com"))
        assertFalse(com.example.data.model.isYouTubeUrl(null))
        assertEquals("YouTube", com.example.data.model.YOUTUBE_NAME)
        assertEquals("https://m.youtube.com", com.example.data.model.YOUTUBE_URL)
    }

    @Test
    fun youTubeUrlsNormalizeToMobile() {
        assertEquals(
            "https://m.youtube.com/watch?v=abc",
            com.example.data.model.normalizeYouTubeUrl(
                "https://www.youtube.com/watch?v=abc", desktopMode = false
            )
        )
        assertEquals(
            "https://m.youtube.com",
            com.example.data.model.normalizeYouTubeUrl(
                "https://www.youtube.com", desktopMode = false
            )
        )
        // Desktop mode and non-YouTube URLs are untouched.
        assertEquals(
            "https://www.youtube.com/watch?v=abc",
            com.example.data.model.normalizeYouTubeUrl(
                "https://www.youtube.com/watch?v=abc", desktopMode = true
            )
        )
        assertEquals(
            "https://example.com",
            com.example.data.model.normalizeYouTubeUrl(
                "https://example.com", desktopMode = false
            )
        )
    }

    @Test
    fun fullscreenOrientationFollowsVideo() {
        val landscape = com.example.data.model.FullscreenOrientation.LANDSCAPE
        val portrait = com.example.data.model.FullscreenOrientation.PORTRAIT
        val sensor = com.example.data.model.FullscreenOrientation.SENSOR
        // Known aspect ratio wins on any site.
        assertEquals(
            landscape,
            com.example.data.model.fullscreenOrientationFor(
                "https://example.com/video", 1920, 1080
            )
        )
        assertEquals(
            portrait,
            com.example.data.model.fullscreenOrientationFor(
                "https://example.com/video", 720, 1280
            )
        )
        // YouTube heuristics without a known aspect.
        assertEquals(
            landscape,
            com.example.data.model.fullscreenOrientationFor(
                "https://m.youtube.com/watch?v=abc"
            )
        )
        assertEquals(
            portrait,
            com.example.data.model.fullscreenOrientationFor(
                "https://m.youtube.com/shorts/abc"
            )
        )
        assertEquals(
            sensor,
            com.example.data.model.fullscreenOrientationFor("https://example.com")
        )
    }

    @Test
    fun fullscreenStateMachineNeverSticks() {
        val m = com.example.data.model.FullscreenEvent.DelegateChanged(
            tabId = "tab1", fullScreen = true, activeTabId = "tab1"
        )
        val reduce: (com.example.data.model.FullscreenState, com.example.data.model.FullscreenEvent) -> com.example.data.model.FullscreenState =
            { state, event -> com.example.data.model.reduceFullscreen(state, event) }
        val empty = com.example.data.model.FullscreenState()

        // Aspect outside fullscreen: stored only, no rotation applied.
        val aspectOnly = reduce(
            empty,
            com.example.data.model.FullscreenEvent.AspectReported(1920, 1080)
        )
        assertFalse(aspectOnly.isFullscreen)
        assertEquals(
            null,
            com.example.data.model.fullscreenOrientationToApply(
                aspectOnly, "https://m.youtube.com/watch?v=abc"
            )
        )

        // Background tab cannot enter fullscreen.
        val background = reduce(
            empty,
            com.example.data.model.FullscreenEvent.DelegateChanged(
                tabId = "tab2", fullScreen = true, activeTabId = "tab1"
            )
        )
        assertFalse(background.isFullscreen)

        // Delegate entry for the active tab, aspect then applies.
        var state = reduce(aspectOnly, m)
        assertTrue(state.isFullscreen)
        assertEquals(
            com.example.data.model.FullscreenOrientation.LANDSCAPE,
            com.example.data.model.fullscreenOrientationToApply(
                state, "https://m.youtube.com/watch?v=abc"
            )
        )

        // Every exit path ends fullscreen and is idempotent.
        val exits = listOf(
            com.example.data.model.FullscreenEvent.DelegateChanged(
                tabId = "tab1", fullScreen = false, activeTabId = "tab1"
            ),
            com.example.data.model.FullscreenEvent.ExitRequested,
            com.example.data.model.FullscreenEvent.ScriptReportedExit,
            com.example.data.model.FullscreenEvent.TabSwitched("tab2"),
            com.example.data.model.FullscreenEvent.PageStarted("tab1"),
            com.example.data.model.FullscreenEvent.AppBackgrounded
        )
        for (exit in exits) {
            val exited = reduce(state, exit)
            assertFalse(exited.isFullscreen)
            assertEquals(null, exited.tabId)
            assertEquals(
                null,
                com.example.data.model.fullscreenOrientationToApply(
                    exited, "https://m.youtube.com/watch?v=abc"
                )
            )
            assertEquals(exited, reduce(exited, exit))
        }

        // Page load in another tab does not end fullscreen.
        assertTrue(
            reduce(
                state,
                com.example.data.model.FullscreenEvent.PageStarted("tab2")
            ).isFullscreen
        )
        // Tab switch clears a stale aspect outside fullscreen.
        assertEquals(
            null,
            reduce(
                aspectOnly,
                com.example.data.model.FullscreenEvent.TabSwitched("tab2")
            ).aspect
        )
        state = reduce(state, com.example.data.model.FullscreenEvent.ExitRequested)
        assertFalse(state.isFullscreen)
    }

    @Test
    fun groupOpenPlanMatchesChrome() {
        // Source already grouped: new tab joins the same group.
        val grouped = com.example.data.model.planOpenInCurrentGroup(
            sourceGroupId = "grp_1",
            existingGroupIds = setOf("grp_1"),
            sourceHost = "youtube.com",
            existingGroupCount = 1
        )
        assertEquals("grp_1", grouped.groupId)
        assertEquals(null, grouped.createGroupName)
        assertFalse(grouped.assignSourceToGroup)
        // Source ungrouped: a group is created and both tabs join it.
        val ungrouped = com.example.data.model.planOpenInCurrentGroup(
            sourceGroupId = null,
            existingGroupIds = emptySet(),
            sourceHost = "www.youtube.com",
            existingGroupCount = 0
        )
        assertEquals(null, ungrouped.groupId)
        assertEquals("youtube.com", ungrouped.createGroupName)
        assertTrue(ungrouped.assignSourceToGroup)
        // Dangling group id from an old session creates a fresh group.
        val dangling = com.example.data.model.planOpenInCurrentGroup(
            sourceGroupId = "grp_gone",
            existingGroupIds = emptySet(),
            sourceHost = "",
            existingGroupCount = 2
        )
        assertEquals("Group", dangling.createGroupName)
        assertTrue(dangling.assignSourceToGroup)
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
        assertFalse(defaults.fingerprintingHardening)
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

    @Test
    fun linkOpenedTabsNeverFocusOmnibox() {
        val m = com.example.data.model.TabOpenSource.LINK
        val explicit = com.example.data.model.TabOpenSource.EXPLICIT_NEW_TAB
        val other = com.example.data.model.TabOpenSource.OTHER
        // Link, group, image, target=_blank and window.open opens load
        // quietly: no omnibox popup, no keyboard, blank or not.
        assertFalse(com.example.data.model.shouldFocusOmniboxOnOpen(m, urlBlank = false))
        assertFalse(com.example.data.model.shouldFocusOmniboxOnOpen(m, urlBlank = true))
        // Duplicate, reopen, translate, add-on and shortcut opens too.
        assertFalse(com.example.data.model.shouldFocusOmniboxOnOpen(other, urlBlank = false))
        assertFalse(com.example.data.model.shouldFocusOmniboxOnOpen(other, urlBlank = true))
        // Only an explicit New Tab landing on the blank homepage may
        // focus search; an explicit open with a URL may not.
        assertTrue(com.example.data.model.shouldFocusOmniboxOnOpen(explicit, urlBlank = true))
        assertFalse(com.example.data.model.shouldFocusOmniboxOnOpen(explicit, urlBlank = false))
    }

    @Test
    fun omniboxSelectAllSurvivesTheFocusingTap() {
        assertEquals(0 to 19, com.example.data.model.selectAllRange(19))
        assertEquals(0 to 0, com.example.data.model.selectAllRange(0))
        // Selection-only change right after focus: keep select-all.
        assertTrue(
            com.example.data.model.shouldKeepSelectAll(
                justFocused = true,
                previousText = "https://example.com",
                newText = "https://example.com"
            )
        )
        // Typing replaces the selection, second tap places the cursor.
        assertFalse(
            com.example.data.model.shouldKeepSelectAll(
                justFocused = true,
                previousText = "https://example.com",
                newText = "x"
            )
        )
        assertFalse(
            com.example.data.model.shouldKeepSelectAll(
                justFocused = false,
                previousText = "https://example.com",
                newText = "https://example.com"
            )
        )
    }

    @Test
    fun tabSwitcherSectionsDecorateGroupsLikeChrome() {
        val groupA = com.example.data.model.TabGroup(
            id = "grp_a", name = "Video",
            color = com.example.data.model.TabGroupColor.ROSE
        )
        val groupB = com.example.data.model.TabGroup(
            id = "grp_b", name = "Work",
            color = com.example.data.model.TabGroupColor.CYAN,
            isCollapsed = true
        )
        val empty = com.example.data.model.TabGroup(id = "grp_empty", name = "Empty")
        fun tab(id: String, groupId: String?) =
            com.example.data.model.BrowserTab(id = id, url = "https://$id.example", groupId = groupId)
        val tabs = listOf(
            tab("t1", "grp_a"),
            tab("t2", null),
            tab("t3", "grp_b"),
            tab("t4", "grp_a"),
            tab("t5", "grp_gone")
        )
        val sections = com.example.data.model.groupTabSections(
            tabs, listOf(groupA, groupB, empty), activeTabId = "t4"
        )
        // Groups in stored order, empty group dropped, ungrouped last,
        // dangling group id falls back to ungrouped.
        assertEquals(3, sections.size)
        assertEquals("grp_a", sections[0].group?.id)
        assertEquals(listOf("t1", "t4"), sections[0].tabs.map { it.id })
        assertTrue(sections[0].containsActiveTab)
        assertEquals("grp_b", sections[1].group?.id)
        assertFalse(sections[1].containsActiveTab)
        assertEquals(null, sections[2].group)
        assertEquals(listOf("t2", "t5"), sections[2].tabs.map { it.id })
        // Collapsed group hides members, expanded shows them.
        assertEquals(
            listOf("t1", "t4"),
            com.example.data.model.visibleTabsInSection(sections[0]).map { it.id }
        )
        assertTrue(com.example.data.model.visibleTabsInSection(sections[1]).isEmpty())
        assertEquals(
            listOf("t2", "t5"),
            com.example.data.model.visibleTabsInSection(sections[2]).map { it.id }
        )
    }
}
