package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ShortcutEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class,
        DownloadEntity::class,
        SavedTabEntity::class,
        AdBlockRuleEntity::class,
        InstalledExtensionEntity::class,
        SiteSettingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HelixDatabase : RoomDatabase() {
    abstract fun shortcutDao(): ShortcutDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun savedTabDao(): SavedTabDao
    abstract fun adBlockRuleDao(): AdBlockRuleDao
    abstract fun installedExtensionDao(): InstalledExtensionDao
    abstract fun siteSettingDao(): SiteSettingDao

    companion object {
        @Volatile
        private var INSTANCE: HelixDatabase? = null

        fun getInstance(context: Context): HelixDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HelixDatabase::class.java,
                    "helix_browser_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
