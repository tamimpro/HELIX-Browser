package com.example.core

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import com.example.MainActivity
import com.example.R
import com.example.data.model.HELIX_TUBE_NAME
import com.example.data.model.HELIX_TUBE_URL

/**
 * Home screen shortcuts: HelixTube and any site the user pins.
 * Every call is guarded; a launcher that refuses shortcuts never crashes us.
 */
object ShortcutHelper {

    /** Intent a shortcut fires: opens Helix straight at [url]. */
    fun openUrlIntent(context: Context, url: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setClass(context, MainActivity::class.java)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

    private fun shortcutInfo(
        context: Context,
        id: String,
        label: String,
        url: String
    ): ShortcutInfo =
        ShortcutInfo.Builder(context, id)
            .setShortLabel(label.take(25))
            .setLongLabel(label.take(25))
            .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(openUrlIntent(context, url))
            .build()

    /** Ask the launcher to pin a shortcut. Returns true when the request went out. */
    fun requestPinShortcut(context: Context, id: String, label: String, url: String): Boolean {
        if (!SafeCall.isSafeWebUrl(url)) return false
        return SafeCall.safeCall("pin-shortcut", false) {
            val manager = context.getSystemService(ShortcutManager::class.java)
                ?: return@safeCall false
            if (!manager.isRequestPinShortcutSupported) return@safeCall false
            manager.requestPinShortcut(shortcutInfo(context, id, label, url), null)
        }
    }

    fun requestPinHelixTube(context: Context): Boolean =
        requestPinShortcut(context, "helixtube", HELIX_TUBE_NAME, HELIX_TUBE_URL)

    fun requestPinSite(context: Context, title: String, url: String): Boolean {
        val label = title.ifBlank {
            runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("Helix site")
        }
        val id = "site_" + url.hashCode().toString().replace("-", "n")
        return requestPinShortcut(context, id, label, url)
    }

    /** Long-press app icon shortcuts: HelixTube first, then Google. */
    fun publishDynamicShortcuts(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        SafeCall.safeRun("dynamic-shortcuts") {
            val manager = context.getSystemService(ShortcutManager::class.java)
                ?: return@safeRun
            manager.dynamicShortcuts = listOf(
                shortcutInfo(context, "helixtube", HELIX_TUBE_NAME, HELIX_TUBE_URL),
                shortcutInfo(context, "google", "Google", "https://www.google.com")
            )
        }
    }
}
