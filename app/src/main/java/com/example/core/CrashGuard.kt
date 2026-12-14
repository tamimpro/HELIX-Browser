package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.MainActivity
import java.io.File
import kotlin.system.exitProcess

/**
 * Last-resort crash handler. If anything still crashes, save a short report
 * and restart into MainActivity with a friendly dialog, instead of the app
 * silently vanishing. A loop guard hands repeat crashes back to the system
 * handler so we never restart forever.
 */
object CrashGuard {
    private const val TAG = "HelixCrashGuard"
    private const val REPORT_FILE = "last_crash.txt"
    private const val STAMP_FILE = "last_crash_at.txt"
    private const val LOOP_WINDOW_MS = 20_000L
    const val EXTRA_CRASH_RESTART = "helix_crash_restart"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            val now = System.currentTimeMillis()
            val lastCrashAt = readStamp(appContext)
            saveReport(appContext, thread, error, now)
            if (now - lastCrashAt < LOOP_WINDOW_MS) {
                // Crashing again right after a restart: stop looping and let
                // the system handler deal with it.
                runCatching { Log.e(TAG, "Crash loop detected, delegating to system handler", error) }
                if (previous != null) {
                    previous.uncaughtException(thread, error)
                } else {
                    exitProcess(2)
                }
                return@setDefaultUncaughtExceptionHandler
            }
            runCatching { Log.e(TAG, "Uncaught crash, restarting with report", error) }
            val restarted = SafeCall.safeRun("crash-restart") {
                val intent = Intent(appContext, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                    )
                    putExtra(EXTRA_CRASH_RESTART, true)
                }
                appContext.startActivity(intent)
            }
            if (!restarted && previous != null) {
                previous.uncaughtException(thread, error)
                return@setDefaultUncaughtExceptionHandler
            }
            exitProcess(2)
        }
    }

    /** Returns the saved crash summary once, then clears it. */
    fun consumeReport(context: Context): String? {
        val file = File(context.filesDir, REPORT_FILE)
        if (!file.exists()) return null
        val text = SafeCall.safeCall("crash-report-read", null as String?) {
            file.readText().take(2000)
        }
        SafeCall.safeRun("crash-report-clear") { file.delete() }
        return text?.takeIf { it.isNotBlank() }
    }

    private fun readStamp(context: Context): Long {
        val file = File(context.filesDir, STAMP_FILE)
        return SafeCall.safeCall("crash-stamp-read", 0L) {
            if (file.exists()) file.readText().trim().toLongOrNull() ?: 0L else 0L
        }
    }

    private fun saveReport(context: Context, thread: Thread, error: Throwable, now: Long) {
        SafeCall.safeRun("crash-report-save") {
            File(context.filesDir, STAMP_FILE).writeText(now.toString())
            val summary = buildString {
                appendLine("${error.javaClass.simpleName}: ${error.message ?: "no message"}")
                appendLine("Thread: ${thread.name}")
                error.stackTrace.take(12).forEach { appendLine("  at $it") }
                error.cause?.let { appendLine("Caused by ${it.javaClass.simpleName}: ${it.message}") }
            }
            File(context.filesDir, REPORT_FILE).writeText(summary)
        }
    }
}
