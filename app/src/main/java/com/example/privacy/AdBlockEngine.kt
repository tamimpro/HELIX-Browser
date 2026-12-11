package com.example.privacy

import android.net.Uri
import com.example.data.local.AdBlockRuleEntity
import com.example.data.model.BrowserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

enum class BlockCategory {
    AD,
    TRACKER,
    MALWARE,
    CUSTOM
}

data class BlockDecision(
    val blocked: Boolean,
    val category: BlockCategory? = null,
    val matchedRule: String? = null
)

data class PrivacyShieldStats(
    val totalBlocked: Int = 0,
    val adsBlocked: Int = 0,
    val trackersBlocked: Int = 0,
    val malwareBlocked: Int = 0,
    val customBlocked: Int = 0,
    val recentBlockedHosts: List<String> = emptyList()
)

/**
 * Local, zero-telemetry request-level blocker invoked from WebViewClient.shouldInterceptRequest
 * BEFORE network bytes are downloaded. Never transmits browsing data to external servers.
 */
class AdBlockEngine {

    private val allowlistHosts = ConcurrentHashMap.newKeySet<String>()
    private val customBlockPatterns = ConcurrentHashMap.newKeySet<String>()
    private val adsCount = AtomicInteger(0)
    private val trackersCount = AtomicInteger(0)
    private val malwareCount = AtomicInteger(0)
    private val customCount = AtomicInteger(0)

    private val _stats = MutableStateFlow(PrivacyShieldStats())
    val stats: StateFlow<PrivacyShieldStats> = _stats.asStateFlow()

    @Volatile
    private var currentSettings: BrowserSettings = BrowserSettings()

    fun updateSettings(settings: BrowserSettings) {
        currentSettings = settings
    }

    fun updateUserRules(rules: List<AdBlockRuleEntity>) {
        allowlistHosts.clear()
        customBlockPatterns.clear()
        rules.filter { it.enabled }.forEach { rule ->
            val cleaned = rule.pattern.trim().lowercase()
            if (cleaned.isNotEmpty()) {
                if (rule.isAllowlist) {
                    allowlistHosts.add(cleaned)
                } else {
                    customBlockPatterns.add(cleaned)
                }
            }
        }
    }

    fun isHostAllowlisted(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val normalized = host.lowercase().removePrefix("www.")
        return allowlistHosts.contains(normalized) || allowlistHosts.contains(host.lowercase())
    }

    fun evaluateRequest(requestUrl: String, pageHost: String?): BlockDecision {
        val settings = currentSettings
        if (!settings.adBlockEnabled && !settings.trackerBlockEnabled && !settings.malwareBlockEnabled) {
            return BlockDecision(false)
        }
        if (isHostAllowlisted(pageHost)) {
            return BlockDecision(false)
        }

        val uri = runCatching { Uri.parse(requestUrl) }.getOrNull() ?: return BlockDecision(false)
        val host = uri.host?.lowercase() ?: return BlockDecision(false)
        val fullUrlLower = requestUrl.lowercase()

        // 1. Custom filter rules
        for (pattern in customBlockPatterns) {
            val cleanPattern = pattern.removePrefix("||").removeSuffix("^")
            if (cleanPattern.isNotEmpty() && (host == cleanPattern || host.endsWith(".$cleanPattern") || fullUrlLower.contains(cleanPattern))) {
                recordBlock(BlockCategory.CUSTOM, host)
                return BlockDecision(true, BlockCategory.CUSTOM, pattern)
            }
        }

        // 2. Malicious / phishing / cryptomining domains
        if (settings.malwareBlockEnabled && matchesDomainSet(host, MALWARE_DOMAINS)) {
            recordBlock(BlockCategory.MALWARE, host)
            return BlockDecision(true, BlockCategory.MALWARE, host)
        }

        // 3. Ad network domains & ad URL tokens
        if (settings.adBlockEnabled) {
            if (matchesDomainSet(host, AD_DOMAINS) || AD_URL_FRAGMENTS.any { fullUrlLower.contains(it) }) {
                recordBlock(BlockCategory.AD, host)
                return BlockDecision(true, BlockCategory.AD, host)
            }
        }

        // 4. Tracker / analytics / telemetry domains
        if (settings.trackerBlockEnabled && matchesDomainSet(host, TRACKER_DOMAINS)) {
            recordBlock(BlockCategory.TRACKER, host)
            return BlockDecision(true, BlockCategory.TRACKER, host)
        }

        return BlockDecision(false)
    }

    private fun matchesDomainSet(host: String, domainSet: Set<String>): Boolean {
        if (domainSet.contains(host)) return true
        var idx = host.indexOf('.')
        while (idx != -1 && idx + 1 < host.length) {
            val parent = host.substring(idx + 1)
            if (domainSet.contains(parent)) return true
            idx = host.indexOf('.', idx + 1)
        }
        return false
    }

    private fun recordBlock(category: BlockCategory, host: String) {
        val ads = if (category == BlockCategory.AD) adsCount.incrementAndGet() else adsCount.get()
        val trk = if (category == BlockCategory.TRACKER) trackersCount.incrementAndGet() else trackersCount.get()
        val mal = if (category == BlockCategory.MALWARE) malwareCount.incrementAndGet() else malwareCount.get()
        val cus = if (category == BlockCategory.CUSTOM) customCount.incrementAndGet() else customCount.get()
        val existingRecent = _stats.value.recentBlockedHosts
        val updatedRecent = (listOf(host) + existingRecent.filterNot { it == host }).take(25)
        _stats.value = PrivacyShieldStats(
            totalBlocked = ads + trk + mal + cus,
            adsBlocked = ads,
            trackersBlocked = trk,
            malwareBlocked = mal,
            customBlocked = cus,
            recentBlockedHosts = updatedRecent
        )
    }

    fun resetStats() {
        adsCount.set(0)
        trackersCount.set(0)
        malwareCount.set(0)
        customCount.set(0)
        _stats.value = PrivacyShieldStats()
    }

    companion object {
        val AD_DOMAINS = setOf(
            "doubleclick.net",
            "googlesyndication.com",
            "googleadservices.com",
            "adservice.google.com",
            "pagead2.googlesyndication.com",
            "tpc.googlesyndication.com",
            "adnxs.com",
            "adsrvr.org",
            "amazon-adsystem.com",
            "criteo.com",
            "criteo.net",
            "pubmatic.com",
            "rubiconproject.com",
            "openx.net",
            "outbrain.com",
            "taboola.com",
            "revcontent.com",
            "mgid.com",
            "zedo.com",
            "adform.net",
            "adroll.com",
            "advertising.com",
            "bidswitch.net",
            "casalemedia.com",
            "contextweb.com",
            "indexww.com",
            "lijit.com",
            "media.net",
            "moatads.com",
            "popads.net",
            "popcash.net",
            "propellerads.com",
            "sharethrough.com",
            "smartadserver.com",
            "spotxchange.com",
            "teads.tv",
            "yieldmo.com",
            "33across.com",
            "adcolony.com",
            "applovin.com",
            "unityads.unity3d.com",
            "vungle.com",
            "inmobi.com"
        )

        val TRACKER_DOMAINS = setOf(
            "google-analytics.com",
            "analytics.google.com",
            "googletagmanager.com",
            "googletagservices.com",
            "connect.facebook.net",
            "pixel.facebook.com",
            "graph.facebook.com",
            "bat.bing.com",
            "clarity.ms",
            "hotjar.com",
            "static.hotjar.com",
            "fullstory.com",
            "mixpanel.com",
            "api.mixpanel.com",
            "segment.io",
            "api.segment.io",
            "amplitude.com",
            "api2.amplitude.com",
            "scorecardresearch.com",
            "quantserve.com",
            "newrelic.com",
            "bam.nr-data.net",
            "sentry.io",
            "branch.io",
            "appsflyer.com",
            "adjust.com",
            "kochava.com",
            "omtrdc.net",
            "demdex.net",
            "everesttech.net",
            "krxd.net",
            "bluekai.com",
            "exelator.com",
            "rlcdn.com",
            "tapad.com",
            "ads-twitter.com",
            "analytics.tiktok.com",
            "sc-static.net",
            "px.ads.linkedin.com"
        )

        val MALWARE_DOMAINS = setOf(
            "coinhive.com",
            "coin-hive.com",
            "authedmine.com",
            "cryptoloot.pro",
            "minero.cc",
            "jsecoin.com",
            "webminepool.com",
            "monerominer.rocks",
            "ppoi.org",
            "malware-check.disconnect.me"
        )

        val AD_URL_FRAGMENTS = listOf(
            "/pagead/js/",
            "/ads/js/",
            "/adserver/",
            "/adsystem/",
            "/doubleclick/",
            "googlesyndication.com/pagead",
            "ad_status.js",
            "prebid.js",
            "popunder.js"
        )
    }
}
