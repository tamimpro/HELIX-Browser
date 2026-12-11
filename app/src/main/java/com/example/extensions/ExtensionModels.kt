package com.example.extensions

import com.example.data.local.InstalledExtensionEntity
import org.json.JSONArray
import org.json.JSONObject

enum class ApiSupportLevel(val label: String) {
    SUPPORTED_WEBVIEW_SHELL("Active in WebView Shell"),
    PARTIAL_BRIDGE("Partial JS Bridge"),
    REQUIRES_NATIVE_CHROMIUM("Requires Native Chromium Build")
}

data class ExtensionApiStatus(
    val apiName: String,
    val neededByMuse: Boolean,
    val status: ApiSupportLevel,
    val explanation: String
)

data class ContentScriptSpec(
    val matches: List<String>,
    val jsFiles: List<String>,
    val cssFiles: List<String>,
    val runAt: String = "document_idle"
)

data class ExtensionRecord(
    val entity: InstalledExtensionEntity,
    val permissions: List<String>,
    val hostPermissions: List<String>,
    val contentScripts: List<ContentScriptSpec>,
    val hasSidePanel: Boolean,
    val hasServiceWorker: Boolean
) {
    val isMusePackage: Boolean
        get() = entity.id == MUSE_EXTENSION_ID ||
            entity.name.contains("Muse", ignoreCase = true)

    val requiresNativeChromium: Boolean
        get() = hasServiceWorker ||
            permissions.any { it in NATIVE_ONLY_PERMISSIONS }

    companion object {
        const val MUSE_EXTENSION_ID = "jnakhhjmpmoohbjgfccbccfoifnmbdjd"
        const val MUSE_WEBSTORE_URL = "https://chromewebstore.google.com/detail/muse-from-meta/$MUSE_EXTENSION_ID"
        const val CHROME_WEBSTORE_URL = "https://chromewebstore.google.com"

        val NATIVE_ONLY_PERMISSIONS = setOf(
            "debugger",
            "tabGroups",
            "declarativeNetRequest",
            "declarativeNetRequestWithHostAccess",
            "cookies",
            "webNavigation",
            "offscreen",
            "alarms",
            "identity"
        )

        fun fromEntity(entity: InstalledExtensionEntity): ExtensionRecord {
            val perms = parseStringList(entity.permissionsJson)
            val hosts = parseStringList(entity.hostPermissionsJson)
            val scripts = parseContentScripts(entity.contentScriptsJson)
            return ExtensionRecord(
                entity = entity,
                permissions = perms,
                hostPermissions = hosts,
                contentScripts = scripts,
                hasSidePanel = !entity.sidePanelPath.isNullOrBlank(),
                hasServiceWorker = !entity.backgroundWorker.isNullOrBlank()
            )
        }

        private fun parseStringList(json: String): List<String> = runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())

        private fun parseContentScripts(json: String): List<ContentScriptSpec> = runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val obj = arr.optJSONObject(idx) ?: JSONObject()
                ContentScriptSpec(
                    matches = obj.optJSONArray("matches")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList(),
                    jsFiles = obj.optJSONArray("js")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList(),
                    cssFiles = obj.optJSONArray("css")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList(),
                    runAt = obj.optString("run_at", "document_idle")
                )
            }
        }.getOrDefault(emptyList())
    }
}

enum class SidePanelDisplayMode {
    HIDDEN,
    MINIMIZED_FLOATING,
    COMPACT_SHEET,
    EXPANDED_SPLIT
}

data class SidePanelUiState(
    val mode: SidePanelDisplayMode = SidePanelDisplayMode.HIDDEN,
    val activeExtensionId: String? = null,
    val activeTitle: String = "Extension Side Panel",
    val localHtmlPath: String? = null,
    val showDiagnostics: Boolean = true
)
