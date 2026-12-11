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

        val DEFAULT_ASTRONOMY_SHORTCUTS = listOf(
            ShortcutEntity(title = "Stellarium Web", url = "https://stellarium-web.org", category = "Planetarium", sortOrder = 0),
            ShortcutEntity(title = "NASA Eyes", url = "https://eyes.nasa.gov", category = "Solar System", sortOrder = 1),
            ShortcutEntity(title = "ESA Sky", url = "https://sky.esa.int", category = "Observatory", sortOrder = 2),
            ShortcutEntity(title = "Aladin Lite", url = "https://aladin.cds.unistra.fr/AladinLite/", category = "Sky Atlas", sortOrder = 3),
            ShortcutEntity(title = "Astrometry.net", url = "https://nova.astrometry.net", category = "Plate Solving", sortOrder = 4),
            ShortcutEntity(title = "SIMBAD", url = "https://simbad.cds.unistra.fr/simbad/", category = "Database", sortOrder = 5)
        )
    }
}
