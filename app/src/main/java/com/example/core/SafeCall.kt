package com.example.core

import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Helix crash-safety rules, in code. See docs/CRASH_SAFETY.md.
 *
 * Rule 1: risky boundaries (engine, files, intents, add-ons, delegates)
 *         never throw into the UI. They go through [safeRun] or [safeCall].
 * Rule 2: GeckoView APIs are UI-thread only. Check [isMainThread] or hop
 *         with [runOnMainThread] before touching the engine.
 * Rule 3: untrusted input (URLs, file names, intents from web pages) is
 *         validated before use.
 */
object SafeCall {
    private const val TAG = "HelixSafe"

    /** Run [block]; swallow and log any failure instead of crashing. */
    fun safeRun(tag: String, block: () -> Unit): Boolean {
        return try {
            block()
            true
        } catch (t: Throwable) {
            runCatching { Log.w(TAG, "$tag failed safely: ${t.javaClass.simpleName}: ${t.message}") }
            false
        }
    }

    /** Run [block] and return its value, or [fallback] on any failure. */
    fun <T> safeCall(tag: String, fallback: T, block: () -> T): T {
        return try {
            block()
        } catch (t: Throwable) {
            runCatching { Log.w(TAG, "$tag failed safely: ${t.javaClass.simpleName}: ${t.message}") }
            fallback
        }
    }

    fun isMainThread(): Boolean = Looper.myLooper() == Looper.getMainLooper()

    /** Run [block] on the main thread, posting if we are not already there. */
    fun runOnMainThread(tag: String, block: () -> Unit) {
        if (isMainThread()) {
            safeRun(tag, block)
        } else {
            Handler(Looper.getMainLooper()).post { safeRun(tag, block) }
        }
    }

    /** Only http and https may be loaded as web pages from untrusted input. */
    fun isSafeWebUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val trimmed = url.trim()
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
    }

    /**
     * Make a server-supplied file name safe to write inside our own folder:
     * no path separators, no traversal, no control characters, bounded length.
     */
    fun sanitizeFileName(raw: String?): String {
        val cleaned = raw.orEmpty()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[\\u0000-\\u001F\\u007F<>:\"|?*]"), "_")
            .trim()
            .trim('.')
            .take(120)
        return cleaned.ifBlank { "helix-download" }
    }
}
