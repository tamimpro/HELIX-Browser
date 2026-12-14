package com.example

import android.app.Application
import com.example.core.CrashGuard

/**
 * App entry point. Deliberately tiny: install the crash guard and nothing
 * else. GeckoView spawns child processes that also run this class, so no
 * engine, database or heavy work may start here.
 */
class HelixApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashGuard.install(this)
    }
}
